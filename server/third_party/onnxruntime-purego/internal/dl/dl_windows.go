//go:build windows

// Package dl loads a shared library and looks up symbols. PhoneBackup patch: purego has no
// Dlopen on Windows, so this uses LoadLibrary/GetProcAddress there.
package dl

import "syscall"

// Open loads the library at path.
func Open(path string) (uintptr, error) {
	h, err := syscall.LoadLibrary(path)
	return uintptr(h), err
}

// Sym returns the address of name in the library.
func Sym(handle uintptr, name string) (uintptr, error) {
	return syscall.GetProcAddress(syscall.Handle(handle), name)
}
