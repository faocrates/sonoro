@rem picondo.ico must contain multiple resolutions inside one file:
@rem 16×16, 32×32, 48×48, 64×64, 128×128, 256×256
windres sonoro.rc -O coff -o sonoro.res
gcc -mwindows sonoro.c sonoro.res -o sonoro.exe
