@echo on
@rem This is where we need to cover the maximum of code to be sure the native compilation won't miss anything

if not defined JAVA_HOME (
    echo ERROR: JAVA_HOME is not set. Install JDK 24 and set JAVA_HOME.
    exit /b 1
)

@rem get the complete jar filename
FOR %%A in (target\midi-backup-translator*.jar) do (set "JAR_PATH=%%A")

@rem We run the application and instruct graalvm to analyze on the fly and update the configuration
set GRAAL_ANALYSIS_FOLDER=./src/main/resources/META-INF/native-image/
%JAVA_HOME%\bin\java -agentlib:native-image-agent=config-merge-dir=%GRAAL_ANALYSIS_FOLDER% -Dmbt-config="./config/config.yml" -jar %JAR_PATH% list
%JAVA_HOME%\bin\java -agentlib:native-image-agent=config-merge-dir=%GRAAL_ANALYSIS_FOLDER% -Dmbt-config="./config/config.yml" -jar %JAR_PATH% backup -d "DS-330" -m "Everything()"
%JAVA_HOME%\bin\java -agentlib:native-image-agent=config-merge-dir=%GRAAL_ANALYSIS_FOLDER% -Dmbt-config="./config/config.yml" -jar %JAR_PATH% restore -d "DS-330"
