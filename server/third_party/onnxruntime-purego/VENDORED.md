# onnxruntime-purego (vendored)

Copy of https://github.com/shota3506/onnxruntime-purego (MIT, see LICENSE), trimmed to the
`onnxruntime` package. Patched so it loads on Windows without cgo: the new `internal/dl`
package uses `syscall.LoadLibrary`/`GetProcAddress` on Windows and `purego.Dlopen` elsewhere,
and `funcs.go`/`version.go`/`runtime.go` use it instead of `purego.Dlopen`/`RegisterLibFunc`.
