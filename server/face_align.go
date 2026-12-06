package main

// Face alignment for SFace: the 5 YuNet landmarks are mapped onto the ArcFace 112x112
// template with a least-squares similarity transform (rotation, uniform scale, shift; the
// same fit OpenCV's FaceRecognizerSF::alignCrop makes), then the face is resampled.

import (
	"image"
	"image/color"
)

// sfaceTemplate is where the eyes, nose tip and mouth corners land in the 112x112 crop.
var sfaceTemplate = [5][2]float32{
	{38.2946, 51.6963}, {73.5318, 51.5014}, {56.0252, 71.7366}, {41.5493, 92.3655}, {70.7299, 92.2041},
}

// alignFace returns the aligned face as RGB planes (0-255), ready for SFace.
func alignFace(img image.Image, lm [5][2]float32) []float32 {
	// Fit dst = [a -b; b a] * src + t over the 5 point pairs.
	var sx, sy, dx, dy float32
	for i := range 5 {
		sx += lm[i][0]
		sy += lm[i][1]
		dx += sfaceTemplate[i][0]
		dy += sfaceTemplate[i][1]
	}
	sx, sy, dx, dy = sx/5, sy/5, dx/5, dy/5
	var num1, num2, den float32
	for i := range 5 {
		x, y := lm[i][0]-sx, lm[i][1]-sy
		u, v := sfaceTemplate[i][0]-dx, sfaceTemplate[i][1]-dy
		num1 += x*u + y*v
		num2 += x*v - y*u
		den += x*x + y*y
	}
	a, b := float32(1), float32(0)
	if den > 0 {
		a, b = num1/den, num2/den
	}
	// Inverse map: src = M^-1 (dst - t), with M^-1 = [a b; -b a] / (a²+b²).
	tx, ty := dx-(a*sx-b*sy), dy-(b*sx+a*sy)
	k := a*a + b*b
	if k == 0 {
		k = 1
	}
	out := make([]float32, 3*sfaceSide*sfaceSide)
	plane := sfaceSide * sfaceSide
	for v := 0; v < sfaceSide; v++ {
		for u := 0; u < sfaceSide; u++ {
			px, py := float32(u)-tx, float32(v)-ty
			x := (a*px + b*py) / k
			y := (-b*px + a*py) / k
			r, g, bl := sampleBilinear(img, x, y)
			i := v*sfaceSide + u
			out[i], out[plane+i], out[2*plane+i] = r, g, bl
		}
	}
	return out
}

// sampleBilinear reads img at a fractional pixel position (0-255 per channel); outside
// the image is black, like OpenCV's default border.
func sampleBilinear(img image.Image, x, y float32) (r, g, b float32) {
	bnd := img.Bounds()
	x0, y0 := int(floor32(x)), int(floor32(y))
	fx, fy := x-float32(x0), y-float32(y0)
	var acc [3]float32
	for j := 0; j < 2; j++ {
		for i := 0; i < 2; i++ {
			w := (1 - abs32(float32(i)-fx)) * (1 - abs32(float32(j)-fy))
			if w == 0 {
				continue
			}
			px, py := bnd.Min.X+x0+i, bnd.Min.Y+y0+j
			if px < bnd.Min.X || py < bnd.Min.Y || px >= bnd.Max.X || py >= bnd.Max.Y {
				continue
			}
			c := pixelRGB(img, px, py)
			acc[0] += w * c[0]
			acc[1] += w * c[1]
			acc[2] += w * c[2]
		}
	}
	return acc[0], acc[1], acc[2]
}

// pixelRGB is a fast path for the decoded JPEG thumbnails (YCbCr) and RGBA images.
func pixelRGB(img image.Image, x, y int) [3]float32 {
	switch im := img.(type) {
	case *image.YCbCr:
		yi, ci := im.YOffset(x, y), im.COffset(x, y)
		r, g, b := color.YCbCrToRGB(im.Y[yi], im.Cb[ci], im.Cr[ci])
		return [3]float32{float32(r), float32(g), float32(b)}
	case *image.RGBA:
		i := im.PixOffset(x, y)
		return [3]float32{float32(im.Pix[i]), float32(im.Pix[i+1]), float32(im.Pix[i+2])}
	}
	r, g, b, _ := img.At(x, y).RGBA()
	return [3]float32{float32(r >> 8), float32(g >> 8), float32(b >> 8)}
}

func floor32(v float32) float32 {
	i := float32(int(v))
	if v < 0 && i != v {
		return i - 1
	}
	return i
}

func abs32(v float32) float32 {
	if v < 0 {
		return -v
	}
	return v
}
