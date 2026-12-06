//go:build !windows

// Package dl loads a shared library and looks up symbols.
package dl

import "github.com/ebitengine/purego"

// Open loads the library at path.
func Open(path string) (uintptr, error) {
	return purego.Dlopen(path, purego.RTLD_NOW|purego.RTLD_GLOBAL)
}

// Sym returns the address of name in the library.
func Sym(handle uintptr, name string) (uintptr, error) {
	return purego.Dlsym(handle, name)
}
