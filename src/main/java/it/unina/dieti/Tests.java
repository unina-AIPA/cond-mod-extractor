package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import java.util.ArrayList;
import java.io.FileOutputStream;

import it.unina.dieti.TestCase;
import it.unina.dieti.TestCaseRunner;
import it.unina.dieti.TestGenerator;
import it.unina.dieti.TestCaseSerialization;

public class Tests {
    static int nIterations = 400;
    static int nThreads = 8;
    static String bioportalGenuineTestLocation = "/home/francesco/condModExtractor/testing-dir/bioportal_genuine_test_suite";
    static String bioportalRandomTestLocation = "/home/francesco/condModExtractor/testing-dir/bioportal_random_test_suite";
    static String bioportalGenuineOutputLocation = "/home/francesco/condModExtractor/testing-dir/BIOPORTAL_GENUINE.txt";
    static String bioportalRandomOutputLocation = "/home/francesco/condModExtractor/testing-dir/BIOPORTAL_RANDOM.txt";
    static String dolceGenuineTestLocation = "/home/francesco/condModExtractor/testing-dir/dolce_genuine_test_suite";
    static String dolceRandomTestLocation = "/home/francesco/condModExtractor/testing-dir/dolce_random_test_suite";
    static String dolceGenuineOutputLocation = "/home/francesco/condModExtractor/testing-dir/DOLCE_GENUINE.txt";
    static String dolceRandomOutputLocation = "/home/francesco/condModExtractor/testing-dir/DOLCE_RANDOM.txt";

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Expected mode.");
            return;
        }

        // Test mode, either GENERATE_SIGNATURES or RUN_EXTRACTORS;
        String mode = args[0];
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();

        if (mode.equals("GENERATE_SIGNATURES")) {
            TestGenerator gen = new TestGenerator(manager, nIterations);
            gen.generate(bioportalGenuineTestLocation, bioportalRandomTestLocation, dolceGenuineTestLocation, dolceRandomTestLocation);
        }
        else if (mode.equals("RUN_ALL_TESTS")) {
            if (args.length < 2) {
                System.out.println("Expected test suite, which can be one of: BIOPORTAL-GENUINE, BIOPORTAL-RANDOM, DOLCE-GENUINE, DOLCE-RANDOM");
                return;
            }
            TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
            String testSuite = args[1];

            if (testSuite.equals("BIOPORTAL-GENUINE")) {
                runTestSet(runner, bioportalGenuineOutputLocation, bioportalGenuineTestLocation);
            }
            else if (testSuite.equals("BIOPORTAL-RANDOM")) {
                runTestSet(runner, bioportalRandomOutputLocation, bioportalRandomTestLocation);
            }
            else if (testSuite.equals("DOLCE-GENUINE")) {
                runTestSet(runner, dolceGenuineOutputLocation, dolceGenuineTestLocation);
            }
            else if (testSuite.equals("DOLCE-RANDOM")) {
                runTestSet(runner, dolceRandomOutputLocation, dolceRandomTestLocation);
            }
            else {
                System.out.println("Invalid test suite.");
                return;
            }
        }
        else if (mode.equals("RUN_ONE_TEST")) {
            if (args.length < 3) {
                System.out.println("Expected test suite and test index, where test suite can be one of: BIOPORTAL-GENUINE, BIOPORTAL-RANDOM, DOLCE-GENUINE, DOLCE-RANDOM");
                return;
            }
            TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
            String testSuite = args[1];
            int testIndex = Integer.parseInt(args[2]);
            if (testSuite.equals("BIOPORTAL-GENUINE")) {
                runTestFromTestSet(runner, bioportalGenuineOutputLocation, bioportalGenuineTestLocation, testIndex);
            }
            else if (testSuite.equals("BIOPORTAL-RANDOM")) {
                runTestFromTestSet(runner, bioportalRandomOutputLocation, bioportalRandomTestLocation, testIndex);
            }
            else if (testSuite.equals("DOLCE-GENUINE")) {
                runTestFromTestSet(runner, dolceGenuineOutputLocation, dolceGenuineTestLocation, testIndex);
            }
            else if (testSuite.equals("DOLCE-RANDOM")) {
                runTestFromTestSet(runner, dolceRandomOutputLocation, dolceRandomTestLocation, testIndex);
            }
            else {
                System.out.println("Invalid test suite.");
                return;
            }

        }
        else {
            System.out.println("Invalid mode.");
        }
    }

    static void runTestSet(TestCaseRunner runner, String outputLocation, String testSuiteLocation) {
        try {
            FileOutputStream output = new FileOutputStream(outputLocation);
            ArrayList<TestCase> tests = TestCaseSerialization.readTestSuite(testSuiteLocation);

            for (TestCase test : tests) {
                runner.run(test, output);
            }
            output.flush();
            output.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void runTestFromTestSet(TestCaseRunner runner, String outputLocation, String testSuiteLocation, int index) {
        try {
            FileOutputStream output = new FileOutputStream(outputLocation, true);
            ArrayList<TestCase> tests = TestCaseSerialization.readTestSuite(testSuiteLocation);

            TestCase test = tests.get(index);
            runner.run(test, output);
            output.flush();
            output.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
