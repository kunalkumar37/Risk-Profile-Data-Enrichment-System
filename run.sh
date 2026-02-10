#!/bin/bash

# Quick Start Script for Risk Profile Data Enrichment
# This script makes it easy to run the application

echo "======================================"
echo "Risk Profile Data Enrichment System"
echo "======================================"
echo ""

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed or not in PATH"
    echo "Please install Maven 3.6 or higher"
    exit 1
fi

# Check if Java is installed
if ! command -v java &> /dev/null; then
    echo "ERROR: Java is not installed or not in PATH"
    echo "Please install JDK 17 or higher"
    exit 1
fi

echo "Java version:"
java -version
echo ""

echo "Maven version:"
mvn -version
echo ""

echo "Building the project..."
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo ""
    echo "ERROR: Build failed"
    exit 1
fi

echo ""
echo "======================================"
echo "Running the enrichment pipeline..."
echo "======================================"
echo ""

java -jar target/data-enrichment-1.0.0.jar

echo ""
echo "======================================"
echo "Done! Check output.csv for results"
echo "======================================"
