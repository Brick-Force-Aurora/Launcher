cd test
del launcher.jar
copy "..\target\jar\launcher.jar" "launcher.jar"
cls
"V:\Java\25\bin\java.exe" -jar launcher.jar --install %*
PAUSE
cd ..
start_installer.bat