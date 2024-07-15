package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.*;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;
import java.io.FileOutputStream;
import java.io.File;
import java.io.PrintStream;

import it.unina.dieti.TestCase;
import it.unina.dieti.TestCaseRunner;
import it.unina.dieti.TestGenerator;
import it.unina.dieti.TestCaseSerialization;


import it.unina.dieti.Extractor;
import it.unina.dieti.OWLAPIExtractor;
import it.unina.dieti.CModExtractor;
import it.unina.dieti.CondModExtractor;
import it.unina.dieti.PrisMExtractor;
import it.unina.dieti.ABoxPreprocessor;
import it.unina.dieti.StatisticsBuilder;


import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;

import java.nio.file.Files;
import java.nio.file.Paths;


public class Tests {
    static int nIterations = 400;
    static int nThreads = 8;
    static String signaturesLocation = "signatures";
    static String reportsLocation = "reports";
    static String bioportalGenuineTestLocation = signaturesLocation + File.separator + "bioportal_genuine_test_suite";
    static String bioportalRandomTestLocation = signaturesLocation + File.separator + "bioportal_random_test_suite";
    static String bioportalGenuineOutputLocation = reportsLocation + File.separator + "bioportal_genuine.txt";
    static String bioportalRandomOutputLocation = reportsLocation + File.separator + "bioportal_random.txt";
    static String dolceGenuineTestLocation = signaturesLocation + File.separator + "dolce_genuine_test_suite";
    static String dolceRandomTestLocation = signaturesLocation + File.separator + "dolce_random_test_suite";
    static String dolceGenuineOutputLocation = reportsLocation + File.separator + "dolce_genuine.txt";
    static String dolceRandomOutputLocation = reportsLocation + File.separator + "dolce_random.txt";
    static String statisticsOutputLocation = reportsLocation + File.separator + "general_statistics.txt";

    private static boolean compareTestCases(TestCase t1, TestCase t2) {
        if (!t1.getOntologyPath().equals(t2.getOntologyPath())) return false;
        if (!t1.getSignatures().equals(t2.getSignatures())) return false;
        if (t1.withPrism() != t2.withPrism()) return false;
        return true;
    }

    private static void extractDiagnostics(OWLOntologyManager manager, TestCase test, PrintStream p) throws OWLOntologyCreationException {
        p.println("Statistics for ontology: " + test.getOntologyPath());

        OWLOntology ontology = manager.loadOntology(IRI.create(test.getOntologyPath()));

        p.println("\tOntology statistics:");
        long tboxAxiomsCount = ontology.getTBoxAxioms(true).size();
        long rboxAxiomsCount = ontology.getRBoxAxioms(true).size();
        long aboxAxiomsCount = ontology.getABoxAxioms(true).size();
        p.println("\tTBox axioms: " + tboxAxiomsCount);
        p.println("\tRBox axioms: " + rboxAxiomsCount);
        p.println("\tTBox + RBox axioms: " + (tboxAxiomsCount + rboxAxiomsCount));
        p.println("\tABox axioms: " + aboxAxiomsCount);

        long conceptCount = 0;
        long roleCount = 0;
        long individualCount = 0;

        for (OWLEntity e : ontology.getSignature()) {
                if (e instanceof OWLNamedIndividual) individualCount++;
                if (e instanceof OWLObjectProperty) roleCount++;
                if (e instanceof OWLDataProperty) roleCount++;
                if (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) conceptCount++;
        }
        p.println("\tConcept count: " + conceptCount);
        p.println("\tRole count: " + roleCount);
        p.println("\tIndividual count: " + individualCount);

        StatisticsBuilder sigLen = new StatisticsBuilder();
        StatisticsBuilder sigConcepts = new StatisticsBuilder();
        StatisticsBuilder sigRoles = new StatisticsBuilder();
        StatisticsBuilder sigIndividuals = new StatisticsBuilder();
        StatisticsBuilder preprocABoxSize = new StatisticsBuilder();
        StatisticsBuilder preprocABoxTime = new StatisticsBuilder();

        long t0 = 0;
        long t1 = 0;
        long aboxSize = 0;

        for (Set<OWLEntity> signature: test.getSignatures()) {
            sigLen.addData(signature.size());
            conceptCount = 0;
            roleCount = 0;
            individualCount = 0;
            for (OWLEntity e : signature) {
                if (e instanceof OWLNamedIndividual) individualCount++;
                if (e instanceof OWLObjectProperty) roleCount++;
                if (e instanceof OWLDataProperty) roleCount++;
                if (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) conceptCount++;
            }
            sigConcepts.addData(conceptCount);
            sigRoles.addData(roleCount);
            sigIndividuals.addData(individualCount);
            t0 = System.currentTimeMillis();
            aboxSize = ABoxPreprocessor.preprocessABox(ontology, signature).size();
            t1 = System.currentTimeMillis();
            preprocABoxSize.addData(aboxSize);
            preprocABoxTime.addData(t1 - t0);
        }

        p.println("\tTest signature statistics:");
        p.println("\t\tSignature length: " + sigLen.computeStatistics().toString());
        p.println("\t\tConcepts in signature: " + sigConcepts.computeStatistics().toString());
        p.println("\t\tRoles in signature: " + sigRoles.computeStatistics().toString());
        p.println("\t\tIndividuals in signature: " + sigIndividuals.computeStatistics().toString());
        p.println("\t\tPreprocessed ABox size: " + preprocABoxSize.computeStatistics().toString());
        p.println("\t\tPreprocessed ABox time: " + preprocABoxTime.computeStatistics().toString());

        manager.removeOntology(ontology);
    }

    private static Extractor makeExtractor(String extractorName) {
        if (extractorName.equals("owlapi-bot")) {
            return new OWLAPIExtractor(ModuleType.BOT);
        }
        else if (extractorName.equals("owlapi-star")) {
            return new OWLAPIExtractor(ModuleType.STAR);
        }
        else if (extractorName.equals("prism-chi-m")) {
            return new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);
        }
        else if (extractorName.equals("cond-owlapi-bot")) {
            return new CondModExtractor(new OWLAPIExtractor(ModuleType.BOT));
        }
        else if (extractorName.equals("cond-owlapi-star")) {
            return new CondModExtractor(new OWLAPIExtractor(ModuleType.STAR));
        }
        else if (extractorName.equals("cond-prism-chi-m")) {
            return new CondModExtractor(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
        }
        else {
            return null;
        }
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Expected mode.");
            return;
        }

        String mode = args[0];
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();

        if (mode.equals("print-statistics")) {
            try {
                if (!Files.exists(Paths.get(reportsLocation))) {
                    System.out.println("Creating the `"+ reportsLocation + "` directory.");
                    Files.createDirectory(Paths.get(reportsLocation));
                } else {
                    if (Files.exists(Paths.get(statisticsOutputLocation))) {
                        System.out.println("Warning: overwriting statistics output file");
                    }
                }

                ArrayList<TestCase> bioportalGenuineTests = TestCaseSerialization.readTestSuite(bioportalGenuineTestLocation);
                ArrayList<TestCase> bioportalRandomTests = TestCaseSerialization.readTestSuite(bioportalRandomTestLocation);
                ArrayList<TestCase> dolceGenuineTests = TestCaseSerialization.readTestSuite(dolceGenuineTestLocation);
                ArrayList<TestCase> dolceRandomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);

                FileOutputStream fileStream = new FileOutputStream(statisticsOutputLocation);
                PrintStream output = new PrintStream(fileStream);

                output.println("BIOPORTAL GENUINE SIGNATURES");

                for (TestCase t : bioportalGenuineTests) {
                    extractDiagnostics(manager, t, output);
                }

                output.println("BIOPORTAL RANDOM SIGNATURES");

                for (TestCase t : bioportalRandomTests) {
                    extractDiagnostics(manager, t, output);
                }

                output.println("DOLCE GENUINE SIGNATURES");

                for (TestCase t : dolceGenuineTests) {
                    extractDiagnostics(manager, t, output);
                }

                output.println("DOLCE RANDOM SIGNATURES");

                for (TestCase t : dolceRandomTests) {
                    extractDiagnostics(manager, t, output);
                }

                fileStream.flush();
                fileStream.close();
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("generate-signatures")) {
            try {
                if (!Files.exists(Paths.get(signaturesLocation))) {
                    System.out.println("Creating the `"+ signaturesLocation + "` directory.");
                    Files.createDirectory(Paths.get(signaturesLocation));
                }
                else {
                    boolean directoryIsNotEmpty = Files.newDirectoryStream(Paths.get(signaturesLocation)).iterator().hasNext();

                    if (directoryIsNotEmpty) {
                        System.out.println("Warning: The signatures directory is not empty, I'm not generating new signatures. If you want new signatures, remove the `" + signaturesLocation + "` directory.");
                        return;
                    }
                }

                TestGenerator gen = new TestGenerator(manager, nIterations);
                gen.generate(bioportalGenuineTestLocation, bioportalRandomTestLocation, dolceGenuineTestLocation, dolceRandomTestLocation);

                if (Generals.debug()) {
                    ArrayList<TestCase> genuineTests = TestCaseSerialization.readTestSuite(dolceGenuineTestLocation);
                    TestCase t = genuineTests.get(0);
                    System.err.println("Printing generated signatures");
                    int counter = 0;
                    for (Set<OWLEntity> signature : t.getSignatures()) {
                        System.err.println("# signature " + counter);
                        counter++;
                        for (OWLEntity e : signature) {
                            System.err.println("\t\t\t" + e.toString());
                        }
                    }
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("run-all-tests")) {
            if (args.length < 3) {
                System.out.println("Expected test suite (which can be one of: BIOPORTAL-GENUINE, BIOPORTAL-RANDOM, DOLCE-GENUINE, DOLCE-RANDOM) and extractor name.");
                return;
            }

            try {
                if (!Files.exists(Paths.get(reportsLocation))) {
                    System.out.println("Creating the `"+ reportsLocation + "` directory.");
                    Files.createDirectory(Paths.get(reportsLocation));
                }

                TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
                String testSuite = args[1];
                String extractorName = args[2];

                Extractor ex = makeExtractor(extractorName);
                if (ex == null) {
                    System.out.println("Invalid extractor name.");
                    return;
                }

                if (testSuite.equals("BIOPORTAL-GENUINE")) {
                    runTestSet(runner, ex, bioportalGenuineOutputLocation, bioportalGenuineTestLocation);
                }
                else if (testSuite.equals("BIOPORTAL-RANDOM")) {
                    runTestSet(runner, ex, bioportalRandomOutputLocation, bioportalRandomTestLocation);
                }
                else if (testSuite.equals("DOLCE-GENUINE")) {
                    runTestSet(runner, ex, dolceGenuineOutputLocation, dolceGenuineTestLocation);
                }
                else if (testSuite.equals("DOLCE-RANDOM")) {
                    runTestSet(runner, ex, dolceRandomOutputLocation, dolceRandomTestLocation);
                }
                else {
                    System.out.println("Invalid test suite.");
                    return;
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("run-single-test")) {
            if (args.length < 5) {
                System.out.println("Usage: <test-suite> <test-index> <extractor-name> <append-output> where test-suite is one of BIOPORTAL-GENUINE, BIOPORTAL-RANDOM, DOLCE-GENUINE, DOLCE-RANDOM");
                return;
            }
            try {
                if (!Files.exists(Paths.get(reportsLocation))) {
                    System.out.println("Creating the `"+ reportsLocation + "` directory.");
                    Files.createDirectory(Paths.get(reportsLocation));
                }

                TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
                boolean appendOutput = Boolean.parseBoolean(args[1]);
                String testSuite = args[2];
                int testIndex = Integer.parseInt(args[3]);
                String extractorName = args[4];
                Extractor ex = makeExtractor(extractorName);
                if (ex == null) {
                    System.out.println("Invalid extractor name.");
                    return;
                }
                if (testSuite.equals("BIOPORTAL-GENUINE")) {
                    runTestFromTestSet(runner, appendOutput, ex, bioportalGenuineOutputLocation, bioportalGenuineTestLocation, testIndex);
                }
                else if (testSuite.equals("BIOPORTAL-RANDOM")) {
                    runTestFromTestSet(runner, appendOutput, ex, bioportalRandomOutputLocation, bioportalRandomTestLocation, testIndex);
                }
                else if (testSuite.equals("DOLCE-GENUINE")) {
                    runTestFromTestSet(runner, appendOutput, ex, dolceGenuineOutputLocation, dolceGenuineTestLocation, testIndex);
                }
                else if (testSuite.equals("DOLCE-RANDOM")) {
                    runTestFromTestSet(runner, appendOutput, ex, dolceRandomOutputLocation, dolceRandomTestLocation, testIndex);
                }
                else {
                    System.out.println("Invalid test suite.");
                    return;
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else {
            System.out.println("Invalid mode.");
        }
    }

    static void runTestSet(TestCaseRunner runner, Extractor ex, String outputLocation, String testSuiteLocation) {
        try {
            if (Files.exists(Paths.get(outputLocation))) {
                System.out.println("Warning: overwriting `" + outputLocation + "` file.");
            }

            FileOutputStream output = new FileOutputStream(outputLocation);
            ArrayList<TestCase> tests = TestCaseSerialization.readTestSuite(testSuiteLocation);

            for (TestCase test : tests) {
                runner.runExtractor(test, output, ex);
            }
            output.flush();
            output.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void runTestFromTestSet(TestCaseRunner runner, boolean appendOutput, Extractor ex, String outputLocation, String testSuiteLocation, int index) {
        try {
            if (Files.exists(Paths.get(outputLocation)) && appendOutput) {
                System.out.println("Warning: overwriting `" + outputLocation + "` file.");
            }

            FileOutputStream output = new FileOutputStream(outputLocation, appendOutput);
            ArrayList<TestCase> tests = TestCaseSerialization.readTestSuite(testSuiteLocation);

            TestCase test = tests.get(index);
            runner.runExtractor(test, output, ex);
            output.flush();
            output.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
