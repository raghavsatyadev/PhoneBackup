package main

import (
	"net"
	"net/http"
	"strings"
)

// guardAPI refuses requests a web page could send to the local backup API:
//   - a cross-site or same-site browser fetch (Sec-Fetch-Site); native clients send none,
//   - a cross-site Origin (the PC app sends none),
//   - a POST that isn't application/json (a page can't send that without a CORS preflight, which we never grant),
//   - unless -lan is set, a Host that isn't this PC (blocks DNS-rebinding pages).
//
// The PC app talks to 127.0.0.1 and always posts JSON, so it is unaffected.
func guardAPI(next http.Handler, lan bool) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if site := strings.ToLower(strings.TrimSpace(r.Header.Get("Sec-Fetch-Site"))); site == "cross-site" || site == "same-site" {
			http.Error(w, `{"error":"cross-site request refused"}`, http.StatusForbidden)
			return
		}
		if origin := r.Header.Get("Origin"); origin != "" && origin != "http://"+r.Host {
			http.Error(w, `{"error":"cross-site request refused"}`, http.StatusForbidden)
			return
		}
		if r.Method == http.MethodPost && !strings.HasPrefix(r.Header.Get("Content-Type"), "application/json") {
			http.Error(w, `{"error":"POST needs Content-Type application/json"}`, http.StatusUnsupportedMediaType)
			return
		}
		if !lan && !isLoopbackHost(r.Host) {
			http.Error(w, `{"error":"use localhost"}`, http.StatusForbidden)
			return
		}
		next.ServeHTTP(w, r)
	})
}

// requirePOST rejects non-POST requests on state-changing routes.
func requirePOST(next http.HandlerFunc) http.HandlerFunc {
	return func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost {
			w.Header().Set("Allow", http.MethodPost)
			writeUploadJSON(w, http.StatusMethodNotAllowed, map[string]string{"error": "POST required"})
			return
		}
		next(w, r)
	}
}

// isLoopbackHost reports whether a Host header (with or without a port) names this PC.
func isLoopbackHost(hostport string) bool {
	host := hostport
	if h, _, err := net.SplitHostPort(hostport); err == nil {
		host = h
	}
	host = strings.Trim(host, "[]")
	return host == "localhost" || host == "127.0.0.1" || host == "::1"
}
