package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import java.util.ArrayList;

public class TestRunner {
    static int nIterations = 400;
    static int nThreads = 16;
    static String bioportalTestLocation = "/home/francesco/condModExtractor/bioportal_test_suite";
    static String dolceTestLocation = "/home/francesco/condModExtractor/dolce_test_suite";

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Expected mode.");
            return;
        }

        // Test mode, either GENERATE_SIGNATURES or RUN_EXTRACTORS;
        String mode = args[0];

        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();

        if (mode.equals("GENERATE_SIGNATURES")) {
            int nIterations = 400;
            it.unina.dieti.TestGenerator gen = new it.unina.dieti.TestGenerator(manager, nIterations);
            gen.generate(bioportalTestLocation, dolceTestLocation);
        }
        else if (mode.equals("RUN_EXTRACTORS")) {
            if (args.length != 3) {
                System.out.println("Expected test-suite and test index");
                return;
            }
            String testSuite = args[1];
            int testIndex = Integer.parseInt(args[2]);

            String testSuiteLocation;

            if (testSuite.equals("BIOPORTAL")) {
                testSuiteLocation = bioportalTestLocation;
            }
            else if (testSuite.equals("DOLCE")) {
                testSuiteLocation = dolceTestLocation;
            }
            else {
                System.out.println("Invalid test suite");
                return;
            }

            try {
                ArrayList<TestCase> tests = it.unina.dieti.TestCaseSerialization.readTestSuite(testSuiteLocation);

                TestCase selectedTest = tests.get(testIndex);
                selectedTest.run(manager, nThreads);
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
