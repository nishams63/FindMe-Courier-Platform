@REM ----------------------------------------------------------------------------
@REM Licensed to the Apache Software Foundation (ASF)
@REM Maven Wrapper script for Windows
@REM ----------------------------------------------------------------------------

@IF "%__MVNW_ARG0__%"=="" SET __MVNW_ARG0__=%~dpnx0
@SET __MVNW_CMD__=
@SET __MVNW_ERROR__=
@SET __MVNW_PSMODULEP_SAVE=%PSModulePath%
@SET PSModulePath=
@FOR /F "usebackq tokens=1* delims==" %%A IN (`powershell -noprofile "& {$scriptDir='%~dp0teleport'; $, $currentDir=$scriptDir.Split('; ');foreach ($d in $currentDir) { if (Test-Path (Join-Path $d 'mvn.cmd')) { Write-Output \"MVNW_CMD=$(Join-Path $d 'mvn.cmd')\"; break} }}"`) DO @(
  IF "%%A"=="MVNW_CMD" SET "__MVNW_CMD__=%%B"
)
@SET PSModulePath=%__MVNW_PSMODULEP_SAVE%

@SET MVNW_HOME=%~dp0.mvn\wrapper
@SET MVNW_JAR=%MVNW_HOME%\maven-wrapper.jar
@SET MVNW_PROPS=%MVNW_HOME%\maven-wrapper.properties

@REM Determine Maven home from properties
@SET MAVEN_PROJECTBASEDIR=%~dp0
@SET MAVEN_USER_HOME=%USERPROFILE%\.m2\wrapper

@IF NOT EXIST "%MVNW_PROPS%" (
  @ECHO Error: Could not find %MVNW_PROPS%
  @EXIT /B 1
)

@REM Extract distributionUrl from properties
@FOR /F "usebackq tokens=1,2 delims==" %%A IN ("%MVNW_PROPS%") DO @(
  IF "%%A"=="distributionUrl" SET "MVNW_DIST_URL=%%B"
)

@REM Determine Maven installation directory
@FOR %%I IN ("%MVNW_DIST_URL%") DO @SET "MVNW_DIST_NAME=%%~nI"
@SET "MAVEN_HOME=%MAVEN_USER_HOME%\dists\%MVNW_DIST_NAME%"

@REM Download Maven if not present
@IF NOT EXIST "%MAVEN_HOME%\bin\mvn.cmd" (
  @ECHO Downloading Maven from %MVNW_DIST_URL%...
  @IF NOT EXIST "%MAVEN_USER_HOME%\dists" @MKDIR "%MAVEN_USER_HOME%\dists"
  @SET "MVNW_ZIP=%MAVEN_USER_HOME%\dists\%MVNW_DIST_NAME%.zip"
  powershell -noprofile -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; (New-Object Net.WebClient).DownloadFile('%MVNW_DIST_URL%', '%MAVEN_USER_HOME%\dists\%MVNW_DIST_NAME%.zip')"
  @IF ERRORLEVEL 1 (
    @ECHO Error downloading Maven
    @EXIT /B 1
  )
  @ECHO Extracting Maven...
  powershell -noprofile -Command "Expand-Archive -Path '%MAVEN_USER_HOME%\dists\%MVNW_DIST_NAME%.zip' -DestinationPath '%MAVEN_USER_HOME%\dists' -Force"
  @IF ERRORLEVEL 1 (
    @ECHO Error extracting Maven
    @EXIT /B 1
  )
)

@REM Run Maven
"%MAVEN_HOME%\bin\mvn.cmd" %*
