package main

// Face grouping storage in library.db:
//
//	face_scans  one row per photo looked at (size, mtime, model), so indexing resumes where it
//	            stopped and a changed photo is looked at again; photos with no faces count too
//	faces       one row per face: box (0..1 of the preview), score, embedding, person
//	people      a person: name (blank until the user names them), sum of member embeddings
//
// New faces join the closest person (cosine similarity to the normalised sum) or start a new
// one, so a person's id never changes once made; renaming to another person's name merges them.

import (
	"database/sql"
	"encoding/binary"
	"math"
	"sort"
	"strings"
)

const faceSchema = `
CREATE TABLE IF NOT EXISTS face_scans (
	photo TEXT PRIMARY KEY, size INTEGER NOT NULL, mod_time TEXT NOT NULL,
	model TEXT NOT NULL, faces INTEGER NOT NULL DEFAULT 0, error TEXT NOT NULL DEFAULT '');
CREATE TABLE IF NOT EXISTS faces (
	id INTEGER PRIMARY KEY, photo TEXT NOT NULL,
	x REAL NOT NULL, y REAL NOT NULL, w REAL NOT NULL, h REAL NOT NULL, score REAL NOT NULL,
	embedding BLOB NOT NULL, person INTEGER NOT NULL DEFAULT 0);
CREATE INDEX IF NOT EXISTS faces_photo ON faces(photo);
CREATE INDEX IF NOT EXISTS faces_person ON faces(person);
CREATE TABLE IF NOT EXISTS people (
	id INTEGER PRIMARY KEY, name TEXT NOT NULL DEFAULT '', centroid BLOB NOT NULL, faces INTEGER NOT NULL DEFAULT 0);
`

// faceMatch is the cosine similarity to a person's centre a face needs to join them. SFace's
// own same-person threshold for two faces is 0.363; a centre is cleaner, so a little higher.
var faceMatch float32 = 0.42

func faceDB(root string) (*sql.DB, error) {
	db, err := libraryDB(root)
	if err != nil {
		return nil, err
	}
	_, err = db.Exec(faceSchema)
	return db, err
}

func encodeVec(v []float32) []byte {
	b := make([]byte, 4*len(v))
	for i, x := range v {
		binary.LittleEndian.PutUint32(b[4*i:], math.Float32bits(x))
	}
	return b
}

func decodeVec(b []byte) []float32 {
	v := make([]float32, len(b)/4)
	for i := range v {
		v[i] = math.Float32frombits(binary.LittleEndian.Uint32(b[4*i:]))
	}
	return v
}

// needsFaceScan reports whether p was never looked at, changed since, or used older models.
func needsFaceScan(db *sql.DB, p libPhoto) bool {
	var size int64
	var mod, model string
	err := db.QueryRow(`SELECT size, mod_time, model FROM face_scans WHERE photo = ?`, p.ID()).Scan(&size, &mod, &model)
	return err != nil || size != p.Size || mod != dbTime(p.ModTime) || model != faceModelTag
}

// saveFaceScan replaces the photo's faces with found (boxes in pixels of a w x h image) and
// files each face under a person.
func saveFaceScan(db *sql.DB, p libPhoto, found []foundFace, w, h int, scanErr string) error {
	tx, err := db.Begin()
	if err != nil {
		return err
	}
	defer tx.Rollback()
	if err := forgetPhotoFaces(tx, p.ID()); err != nil {
		return err
	}
	people, err := loadCentroids(tx)
	if err != nil {
		return err
	}
	used := map[int64]bool{} // one face per person per photo
	for _, f := range found {
		person := int64(0)
		best := faceMatch
		for id, c := range people {
			if used[id] {
				continue
			}
			if s := dot(normalize(c), f.Embedding); s >= best {
				person, best = id, s
			}
		}
		if person == 0 {
			res, err := tx.Exec(`INSERT INTO people (centroid, faces) VALUES (?, 1)`, encodeVec(f.Embedding))
			if err != nil {
				return err
			}
			person, _ = res.LastInsertId()
			people[person] = append([]float32(nil), f.Embedding...)
		} else {
			c := people[person]
			for i := range c {
				c[i] += f.Embedding[i]
			}
			if _, err := tx.Exec(`UPDATE people SET centroid = ?, faces = faces + 1 WHERE id = ?`, encodeVec(c), person); err != nil {
				return err
			}
		}
		used[person] = true
		fw, fh := float32(w), float32(h)
		if _, err := tx.Exec(`INSERT INTO faces (photo, x, y, w, h, score, embedding, person) VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
			p.ID(), f.X/fw, f.Y/fh, f.W/fw, f.H/fh, f.Score, encodeVec(f.Embedding), person); err != nil {
			return err
		}
	}
	if _, err := tx.Exec(`INSERT OR REPLACE INTO face_scans (photo, size, mod_time, model, faces, error) VALUES (?, ?, ?, ?, ?, ?)`,
		p.ID(), p.Size, dbTime(p.ModTime), faceModelTag, len(found), scanErr); err != nil {
		return err
	}
	return tx.Commit()
}

// forgetPhotoFaces removes a photo's faces and takes them out of their people's centres.
func forgetPhotoFaces(tx *sql.Tx, photo string) error {
	rows, err := tx.Query(`SELECT person, embedding FROM faces WHERE photo = ?`, photo)
	if err != nil {
		return err
	}
	type old struct {
		person int64
		vec    []float32
	}
	var olds []old
	for rows.Next() {
		var o old
		var b []byte
		if err := rows.Scan(&o.person, &b); err != nil {
			rows.Close()
			return err
		}
		o.vec = decodeVec(b)
		olds = append(olds, o)
	}
	rows.Close()
	for _, o := range olds {
		var cb []byte
		if err := tx.QueryRow(`SELECT centroid FROM people WHERE id = ?`, o.person).Scan(&cb); err != nil {
			continue
		}
		c := decodeVec(cb)
		for i := range min(len(c), len(o.vec)) {
			c[i] -= o.vec[i]
		}
		if _, err := tx.Exec(`UPDATE people SET centroid = ?, faces = faces - 1 WHERE id = ?`, encodeVec(c), o.person); err != nil {
			return err
		}
	}
	if _, err := tx.Exec(`DELETE FROM people WHERE faces <= 0`); err != nil {
		return err
	}
	_, err = tx.Exec(`DELETE FROM faces WHERE photo = ?`, photo)
	return err
}

func loadCentroids(tx *sql.Tx) (map[int64][]float32, error) {
	rows, err := tx.Query(`SELECT id, centroid FROM people`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	out := map[int64][]float32{}
	for rows.Next() {
		var id int64
		var b []byte
		if err := rows.Scan(&id, &b); err != nil {
			return nil, err
		}
		out[id] = decodeVec(b)
	}
	return out, rows.Err()
}

// GalleryPerson is one entry of /api/gallery/people.
type GalleryPerson struct {
	ID     int64  `json:"id"`
	Name   string `json:"name"`
	Photos int    `json:"photos"`
	Face   int64  `json:"face"` // face id for /api/gallery/face: the clearest, largest one
}

type faceRef struct {
	id, person int64
	photo      string
	quality    float64
}

func loadFaceRefs(db *sql.DB) ([]faceRef, error) {
	rows, err := db.Query(`SELECT id, person, photo, score * w * h FROM faces`)
	if err != nil {
		return nil, err
	}
	defer rows.Close()
	var out []faceRef
	for rows.Next() {
		var f faceRef
		if err := rows.Scan(&f.id, &f.person, &f.photo, &f.quality); err != nil {
			return nil, err
		}
		out = append(out, f)
	}
	return out, rows.Err()
}

// listPeople returns the people seen in at least minPhotos of the photos in exists, most
// photographed first.
func listPeople(db *sql.DB, exists map[string]bool, minPhotos int) ([]GalleryPerson, error) {
	refs, err := loadFaceRefs(db)
	if err != nil {
		return nil, err
	}
	names := map[int64]string{}
	rows, err := db.Query(`SELECT id, name FROM people`)
	if err != nil {
		return nil, err
	}
	for rows.Next() {
		var id int64
		var n string
		if rows.Scan(&id, &n) == nil {
			names[id] = n
		}
	}
	rows.Close()
	type agg struct {
		photos map[string]bool
		face   faceRef
	}
	by := map[int64]*agg{}
	for _, f := range refs {
		if !exists[f.photo] {
			continue
		}
		a := by[f.person]
		if a == nil {
			a = &agg{photos: map[string]bool{}, face: f}
			by[f.person] = a
		}
		a.photos[f.photo] = true
		if f.quality > a.face.quality {
			a.face = f
		}
	}
	out := []GalleryPerson{}
	for id, a := range by {
		if len(a.photos) < minPhotos {
			continue
		}
		out = append(out, GalleryPerson{ID: id, Name: names[id], Photos: len(a.photos), Face: a.face.id})
	}
	sort.Slice(out, func(i, j int) bool {
		if (out[i].Name != "") != (out[j].Name != "") {
			return out[i].Name != "" // named people first
		}
		if out[i].Photos != out[j].Photos {
			return out[i].Photos > out[j].Photos
		}
		return out[i].ID < out[j].ID
	})
	return out, nil
}

// photoPeople maps every photo id to the distinct people in it.
func photoPeople(db *sql.DB) map[string][]int64 {
	out := map[string][]int64{}
	rows, err := db.Query(`SELECT photo, person FROM faces ORDER BY x`)
	if err != nil {
		return out
	}
	defer rows.Close()
	seen := map[string]map[int64]bool{}
	for rows.Next() {
		var photo string
		var person int64
		if rows.Scan(&photo, &person) == nil {
			if seen[photo] == nil {
				seen[photo] = map[int64]bool{}
			}
			if !seen[photo][person] {
				seen[photo][person] = true
				out[photo] = append(out[photo], person)
			}
		}
	}
	return out
}

// renamePerson names person id. A name another person already has merges id into that
// person; the id that remains is returned.
func renamePerson(db *sql.DB, id int64, name string) (int64, error) {
	name = strings.TrimSpace(name)
	tx, err := db.Begin()
	if err != nil {
		return 0, err
	}
	defer tx.Rollback()
	var cb []byte
	var count int
	if err := tx.QueryRow(`SELECT centroid, faces FROM people WHERE id = ?`, id).Scan(&cb, &count); err != nil {
		return 0, err
	}
	var other int64
	var ob []byte
	var ocount int
	if name != "" {
		_ = tx.QueryRow(`SELECT id, centroid, faces FROM people WHERE name = ? COLLATE NOCASE AND id != ? ORDER BY id LIMIT 1`, name, id).Scan(&other, &ob, &ocount)
	}
	if other == 0 {
		if _, err := tx.Exec(`UPDATE people SET name = ? WHERE id = ?`, name, id); err != nil {
			return 0, err
		}
		return id, tx.Commit()
	}
	c, oc := decodeVec(cb), decodeVec(ob)
	for i := range min(len(c), len(oc)) {
		oc[i] += c[i]
	}
	stmts := []struct {
		q    string
		args []any
	}{
		{`UPDATE faces SET person = ? WHERE person = ?`, []any{other, id}},
		{`UPDATE people SET centroid = ?, faces = ? WHERE id = ?`, []any{encodeVec(oc), count + ocount, other}},
		{`DELETE FROM people WHERE id = ?`, []any{id}},
	}
	for _, s := range stmts {
		if _, err := tx.Exec(s.q, s.args...); err != nil {
			return 0, err
		}
	}
	return other, tx.Commit()
}

// faceBox returns the photo and box (0..1) of one face.
func faceBox(db *sql.DB, id int64) (photo string, x, y, w, h float64, err error) {
	err = db.QueryRow(`SELECT photo, x, y, w, h FROM faces WHERE id = ?`, id).Scan(&photo, &x, &y, &w, &h)
	return
}

// faceProgress counts photos looked at with the current models.
func faceProgress(db *sql.DB, exists map[string]bool) int {
	rows, err := db.Query(`SELECT photo FROM face_scans WHERE model = ?`, faceModelTag)
	if err != nil {
		return 0
	}
	defer rows.Close()
	n := 0
	for rows.Next() {
		var p string
		if rows.Scan(&p) == nil && exists[p] {
			n++
		}
	}
	return n
}
