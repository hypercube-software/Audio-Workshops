@echo on
if not defined JAVA_HOME (
    echo ERROR: JAVA_HOME is not set. Install JDK 24 and set JAVA_HOME.
    exit /b 1
)

..\..\mvnw -Posx-arm -DskipTests -B clean package
