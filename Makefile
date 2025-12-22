# Star Charts (Constellations 3D) Makefile
#
# Targets:
#   make          - Build JAR file (default)
#   make jar      - Build JAR file
#   make app      - Build macOS .app bundle (unsigned)
#   make run      - Build and run the JAR
#   make run-app  - Build and run the .app bundle
#   make clean    - Remove build artifacts
#   make distclean - Remove all generated files including dist
#
# Requirements:
#   - Java 14+ (for jpackage)

SHELL := /bin/bash

# Check for Java availability (actually test javac, not just if it exists)
JAVA_WORKS := $(shell javac -version 2>&1 | grep -q "javac" && echo yes)

.PHONY: check-java
check-java:
ifneq ($(JAVA_WORKS),yes)
	@echo "Error: Java compiler (javac) not found."
ifeq ($(shell uname),Darwin)
	@echo "Install Java on macOS with brew install openjdk and add it to your PATH."
else
	@echo "Please install a Java Development Kit (JDK)."
endif
	@exit 1
endif

# Directories
PROJECT_DIR := $(shell pwd)
BUILD_DIR := $(PROJECT_DIR)/build
DIST_DIR := $(PROJECT_DIR)/dist

# Java settings
JAVAC := javac
JAVA := java
JAR := jar
JPACKAGE := jpackage
JAVAC_FLAGS := -Xlint:-deprecation -Xlint:-removal

# Output files
JAR_FILE := $(DIST_DIR)/StarCharts.jar
APP_BUNDLE := $(DIST_DIR)/StarCharts.app
MAIN_CLASS := StarCharts.Constellations3D

# Source files
SOURCES := \
	StarCharts/Constellations3D.java \
	myutil/AppletFrame.java \
	myutil/GL.java \
	myutil/SL.java \
	myutil/Format.java \
	myutil/GridPanel.java

# Data files to include in JAR
DATA_FILES := \
	StarCharts/data/catalog \
	StarCharts/data/notes \
	StarCharts/data/DefaultConstL.cln \
	StarCharts/data/CONSTLABEL.CLA \
	StarCharts/data/constb.cby \
	StarCharts/data/NebulaNames.txt \
	StarCharts/data/mw_sh1.dat \
	StarCharts/data/mw_sh2.dat \
	StarCharts/data/mw_sh3.dat \
	StarCharts/data/mw_sh4.dat \
	StarCharts/data/mw_sh5.dat

# App bundle settings
APP_NAME := StarCharts
DISPLAY_NAME := Constellations 3D
BUNDLE_ID := edu.princeton.vanderbei.starcharts
VERSION := 1.0.0

# Default target
.PHONY: all
all: jar

# Compile Java sources and create JAR
.PHONY: jar
jar: check-java $(JAR_FILE)

$(JAR_FILE): $(SOURCES) $(DATA_FILES)
	@echo "=== Compiling Java sources ==="
	@mkdir -p $(BUILD_DIR) $(DIST_DIR)
	$(JAVAC) -d $(BUILD_DIR) -sourcepath . $(JAVAC_FLAGS) $(SOURCES)
	@echo "=== Copying data files ==="
	@mkdir -p $(BUILD_DIR)/StarCharts/data
	@cp StarCharts/data/* $(BUILD_DIR)/StarCharts/data/
	@echo "=== Creating JAR file ==="
	cd $(BUILD_DIR) && $(JAR) cfe $(JAR_FILE) $(MAIN_CLASS) StarCharts/ myutil/
	@echo "Build complete: $(JAR_FILE)"
	@read -p "Would you like to run the application? [y/N] " answer; \
	if [ "$$answer" = "y" ] || [ "$$answer" = "Y" ]; then \
		if command -v java >/dev/null 2>&1; then \
			echo "=== Running $(JAR_FILE) ==="; \
			java -jar $(JAR_FILE); \
		else \
			echo "Error: Java not found in PATH"; \
			echo ""; \
			echo "To install Java via Homebrew:"; \
			echo "  brew install openjdk"; \
			echo ""; \
			echo "Or install a specific version:"; \
			echo "  brew install openjdk@21"; \
			echo ""; \
			echo "After installation, you may need to add it to your PATH:"; \
			echo "  echo 'export PATH=\"/opt/homebrew/opt/openjdk/bin:\$$PATH\"' >> ~/.zshrc"; \
		fi \
	fi

# Build macOS .app bundle (unsigned)
.PHONY: app
app: $(APP_BUNDLE)

$(APP_BUNDLE): $(JAR_FILE)
	@echo "=== Creating macOS App Bundle ==="
	@rm -rf $(APP_BUNDLE)
	$(JPACKAGE) \
		--type app-image \
		--name "$(APP_NAME)" \
		--input $(DIST_DIR) \
		--main-jar StarCharts.jar \
		--main-class $(MAIN_CLASS) \
		--dest $(DIST_DIR) \
		--app-version $(VERSION) \
		--vendor "Vanderbei" \
		--mac-package-identifier $(BUNDLE_ID) \
		--mac-package-name "$(DISPLAY_NAME)" \
		--java-options "-Xmx512m"
	@echo "App bundle created: $(APP_BUNDLE)"
	@read -p "Would you like to run the application? [y/N] " answer; \
	if [ "$$answer" = "y" ] || [ "$$answer" = "Y" ]; then \
		echo "=== Running $(APP_BUNDLE) ==="; \
		open $(APP_BUNDLE); \
	fi

# Run the JAR
.PHONY: run
run: jar
	@echo "=== Running Star Charts ==="
	$(JAVA) -jar $(JAR_FILE)

# Run the app bundle
.PHONY: run-app
run-app: app
	@echo "=== Running Star Charts App ==="
	open $(APP_BUNDLE)

# Clean build artifacts
.PHONY: clean
clean:
	@echo "=== Cleaning build artifacts ==="
	rm -rf $(BUILD_DIR)
	rm -f $(JAR_FILE)
	@echo "Clean complete"

# Clean everything including dist
.PHONY: distclean
distclean: clean
	@echo "=== Removing all generated files ==="
	rm -rf $(DIST_DIR)
	@echo "Distclean complete"

# Help
.PHONY: help
help:
	@echo "Star Charts (Constellations 3D) Makefile"
	@echo ""
	@echo "Usage: make [target]"
	@echo ""
	@echo "Targets:"
	@echo "  all        - Build JAR file (default)"
	@echo "  jar        - Build JAR file"
	@echo "  app        - Build macOS .app bundle (unsigned)"
	@echo "  run        - Build and run the JAR"
	@echo "  run-app    - Build and run the .app bundle"
	@echo "  clean      - Remove build artifacts"
	@echo "  distclean  - Remove all generated files including dist"
	@echo "  help       - Show this help message"
