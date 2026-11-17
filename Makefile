JAVA ?= java
JAVAC ?= javac
JAR ?= jar

SOURCES := $(shell find src/main/java -type f -name '*.java')
CLASS_DIR := build/classes
APP_JAR := build/nangor-blast.jar
MAIN_CLASS := nangor.Main
MAIN_CLASS_FILE := $(CLASS_DIR)/$(subst .,/,$(MAIN_CLASS)).class

.PHONY: all compile build run clean

all: build

compile:
	rm -rf "$(CLASS_DIR)"
	mkdir -p "$(CLASS_DIR)"
	$(JAVAC) --release 17 -d "$(CLASS_DIR)" $(SOURCES)

build: compile
	@test -f "$(MAIN_CLASS_FILE)" || { echo "Kelas utama $(MAIN_CLASS) belum tersedia." >&2; exit 1; }
	$(JAR) --create --file "$(APP_JAR)" --main-class "$(MAIN_CLASS)" -C "$(CLASS_DIR)" . -C . config

run: build
	$(JAVA) -jar "$(APP_JAR)"

clean:
	rm -rf build
