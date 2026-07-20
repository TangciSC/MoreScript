@rem
@rem Gradle 9.4.1 wrapper for MoreScript
@rem Uses local installation at C:/Users/36301/.gradle/wrapper/dists/gradle-9.4.1
@rem

@if "%DEBUG%"=="" @echo off
@rem ##########################################################################
@rem
@rem  Gradle startup script for Windows
@rem
@rem ##########################################################################

set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set APP_HOME=%DIRNAME%

set GRADLE_HOME=C:\Users\36301\.gradle\wrapper\dists\gradle-9.4.1

if exist "%GRADLE_HOME%\bin\gradle.bat" goto init

echo ERROR: Gradle not found at %GRADLE_HOME%
echo Please ensure Gradle 9.4.1 is installed at the expected location.
exit /b 1

:init
set DEFAULT_JVM_OPTS="-Xmx64m" "-Xms64m"

@rem Find java.exe
if defined JAVA_HOME goto findJavaFromJavaHome

set JAVA_EXE=java.exe
%JAVA_EXE% -version >NUL 2>&1
if %ERRORLEVEL% equ 0 goto execute

echo ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH.
exit /b 1

:findJavaFromJavaHome
set JAVA_HOME=%JAVA_HOME:"=%
set JAVA_EXE=%JAVA_HOME%/bin/java.exe

if exist "%JAVA_EXE%" goto execute

echo ERROR: JAVA_HOME is set to an invalid directory: %JAVA_HOME%
exit /b 1

:execute
@rem Setup the command line
set CLASSPATH=

@rem Execute Gradle
"%GRADLE_HOME%\bin\gradle.bat" %*

:end
