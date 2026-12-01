# Nangor Blast - otomasi build. Butuh JDK 17+ dan Maven (mvn) di PATH.
MVN ?= mvn
JAR := target/nangor-blast.jar

.PHONY: build run run-gui map-maker test clean help

help:
	@echo "make build      - kompilasi + paket jar (tanpa tes)"
	@echo "make run        - mode terminal"
	@echo "make run-gui    - mode GUI Swing"
	@echo "make map-maker  - buka Map Maker langsung"
	@echo "make test       - seluruh unit test dan tes integrasi"
	@echo "make clean      - hapus folder target"

build:
	$(MVN) -q -DskipTests package

run: build
	java -jar $(JAR)

run-gui: build
	java -jar $(JAR) --gui

map-maker: build
	java -cp $(JAR) nangor.tools.MapMakerApp

test:
	$(MVN) -q test

clean:
	$(MVN) -q clean
