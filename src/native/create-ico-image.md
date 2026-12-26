# Regenerate Sonoro's multi-resolution Windows icon

From the Sonoro repository root using ImageMagick:

```sh
magick src/main/resources/image/icon/sonoro-16.png src/main/resources/image/icon/sonoro-32.png src/main/resources/image/icon/sonoro-48.png src/main/resources/image/icon/sonoro-64.png src/main/resources/image/icon/sonoro-128.png src/main/resources/image/icon/sonoro-256.png -alpha on -background none src/native/sonoro.ico
```

The existing Sonoro icon is retained. Only regenerate if artwork changes. Run `build-launcher.bat` afterward to rebuild the COFF resource and EXE.
