# How to run tests
This document explains how to run the suite of experiments
that is companion to "Effective and Fast Module Extraction for Nonempty ABoxes".

The prerequisites for executing experiments are:
- a JDK implementation for Java 8 (like openjdk-8)
- Apache maven (<https://maven.apache.org/>)
- A POSIX-compliant shell, such as bash

Once you have all the prerequisites set up, you can follow the following instructions.

## Step 1. Install PrisM
Obtain PrisM's jar following the instructions at <https://github.com/anaphylactic/PrisM>.
Specifically, after downloading PrisM's source code, you must run:

```
$ cd /path/to/PrisM/sources/
$ mkdir repo
$ mvn deploy:deploy-file -Durl=file:repo/ -Dfile=lib/RDFox/<platform>/JRDFox.jar -DgroupId=uk.ac.ox.cs -DartifactId=JRDFox -Dpackaging=jar -Dversion=build2213
$ mvn install
```

where `<platform>` should be Mac, Linux or Windows.

This sequence of commands creates a `target/` directory containing the
jar `uber-PrisM-0.0.1-SNAPSHOT.jar`.

From now on we shall use the variable `$PRISM_JAR`
to refer to the path to `uber-PrisM-0.0.1-SNAPSHOT.jar`.

## Step 2. Run tests
To run tests, you need a POSIX-compliant shell (such as bash)
and you have to run the following command:

> $ ./run_tests.sh $PRISM_JAR [<max-allowed-memory>]

where `<max-allowed-memory>` is optional and is specified in the same format as the format used by option `-Xmx` of the JVM,
i.e. it should consist of a natural number followed by a unit measure (`M` for MBs and `G` for GBs).
So for example if you want to run tests allowing up to 190 GB of RAM, you can execute:

> $ ./run_tests.sh $PRISM_JAR 190G

If you don't provide `<max-allowed-memory>`, then 16GB will be used as memory limit.


Executing the `run_tests.sh` script creates a directory `signatures/` containing
the following files:
- `bioportal_genuine_test_suite`
- `bioportal_random_test_suite`
- `dolce_genuine_test_suite`
- `dolce_random_test_suite`

each of them stores the list of signatures that must be used in each test type.

and a directory `reports/` containing
the following files:
- `bioportal_genuine.txt` with the statistics for the module extractors applied to Bioportal ontologies over genuine signatures
- `bioportal_random.txt` with the statistics for the module extractors applied to Bioportal ontologies over random signatures
- `dolce_genuine.txt` with the statistics for the module extractors applied to Dolce ontologies over genuine signatures
- `dolce_random.txt` with the statistics for the module extractors applied to Dolce ontologies over random signatures
- `general_statistics.txt` with the statistics about the generated signatures and the ABox extracted by the conditional module extractors

