set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" src/main/java/com/hasbreo/lottresults/Rules.java ci/RulesTest.java
java -cp "$out" com.hasbreo.lottresults.RulesTest
