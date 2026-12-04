.PHONY: build test run gui pvp web smoke docs clean

JAR := target/nangor-blast.jar
PYTHON ?= python3

build:
	mvn -q -DskipTests package

test:
	mvn -q test

run: build
	java -jar $(JAR)

gui: build
	java -jar $(JAR) --gui

pvp: build
	java -jar $(JAR) --pvp

web: build
	mkdir -p web
	cp .github/pages/index.html web/index.html
	cp $(JAR) web/nangor-blast.jar

# Uji keyboard nyata pada pseudo-terminal (macOS/Linux, perlu Python 3).
smoke: build
	$(PYTHON) scripts/terminal_smoke.py

# Regenerasi PDF di doc/ (perlu: pip install -r scripts/requirements-docs.txt).
docs:
	$(PYTHON) scripts/build_docs.py

clean:
	mvn -q clean
	rm -f web/nangor-blast.jar
