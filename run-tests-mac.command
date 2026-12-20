#!/bin/bash
cd "$(dirname "$0")"
docker run --rm -v "$PWD":/app -v uqu-hub-maven:/root/.m2 -w /app maven:3.9.9-eclipse-temurin-17 mvn -B test
echo "BUILD SUCCESS + Failures: 0, Errors: 0 = all tests passed."
read -r
