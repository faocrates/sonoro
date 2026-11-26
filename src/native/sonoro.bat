@echo off
setlocal

set "BIN_DIR=%~dp0"
set "JAVA_HOME=%BIN_DIR%.."

"%BIN_DIR%javaw.exe" ^
    -Dfile.encoding=UTF-8 ^
    --enable-native-access=ALL-UNNAMED ^
    --enable-native-access=javafx.graphics ^
    --enable-native-access=javafx.web ^
    --add-modules=javafx.controls,javafx.fxml,javafx.web ^
    "-Djava.library.path=%BIN_DIR%." ^
    -cp "%JAVA_HOME%\lib\*" ^
    uk.co.connectina.sonoro.Main %*

endlocal