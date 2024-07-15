#!/bin/sh

PRISM_LOCATION="$1"

if [ -z "$PRISM_LOCATION" ];
then
    echo "Error: missing PrisM's jar location as input parameter"
    exit 1
fi

MAX_MEMORY="${2:-16G}"

TESTSUITE_LOCATION="./owlapi-modularity-3.4.10-jar-with-dependencies.jar"

generate_signatures() {
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}" it.unina.dieti.Tests generate-signatures
}

run_bioportal_test() {
    must_append="$1"
    shift
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "$must_append" "$@" "owlapi-bot"
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "true" "$@" "owlapi-star"
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "true" "$@" "cond-owlapi-bot"
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "true" "$@" "cond-owlapi-star"
}

run_dolce_test() {
    must_append="$1"
    shift
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "$must_append" "$@" "owlapi-star"
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "true" "$@" "cond-owlapi-star"
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "true" "$@" "prism-chi-m"
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests run-single-test "true" "$@" "cond-prism-chi-m"
}

print_statistics() {
    java "-Xmx${MAX_MEMORY}" -cp "${TESTSUITE_LOCATION}:${PRISM_LOCATION}"  it.unina.dieti.Tests print-statistics
}

echo "Generating signatures"
generate_signatures

# BIOPORTAL
bioportal_ontology_count="17"
test_index=0

echo "Running Bioportal tests"
while [ "$test_index" -lt "$bioportal_ontology_count" ];
do
    if [ "$test_index" -eq 0 ];
    then
        append_output="false"
    else
        append_output="true"
    fi
    run_bioportal_test "${append_output}" "BIOPORTAL-GENUINE" "${test_index}"
    run_bioportal_test "${append_output}" "BIOPORTAL-RANDOM" "${test_index}"
    test_index=$(($test_index + 1))
done

# DOLCE
dolce_ontology_count="8"
test_index=0

echo "Running Dolce tests"
while [ "$test_index" -lt "$dolce_ontology_count" ];
do
    if [ "$test_index" -eq 0 ];
    then
        append_output="false"
    else
        append_output="true"
    fi
    run_dolce_test "${append_output}" "DOLCE-GENUINE" "${test_index}"
    run_dolce_test "${append_output}" "DOLCE-RANDOM" "${test_index}"
    test_index=$(($test_index + 1))
done
