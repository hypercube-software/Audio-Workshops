@echo on
if not defined JAVA_HOME (
    echo ERROR: JAVA_HOME is not set. Install JDK 24 and set JAVA_HOME.
    exit /b 1
)

@rem https://stackoverflow.com/questions/75006480/javafx-maven-platform-specific-build-mac-aarm64-qualifier
..\..\mvnw -Posx-intel -DskipTests -B clean package
