@echo on

if not defined JAVA_HOME (
    echo ERROR: JAVA_HOME is not set. Install JDK 24 and set JAVA_HOME.
    exit /b 1
)

@rem get the complete jar filename
FOR %%A in (target\synth-ripper*.jar) do (set "JAR_PATH=%%A")

@rem We run the application and instruct graalvm to analyze on the fly and update the configuration
set GRAAL_ANALYSIS_FOLDER=./src/main/resources/META-INF/native-image/
%JAVA_HOME%\bin\java -agentlib:native-image-agent=config-merge-dir=%GRAAL_ANALYSIS_FOLDER% -jar %JAR_PATH% rip -c "./config/config-analysis.yml"
