package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.*;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;
import java.io.FileOutputStream;
import java.io.PrintStream;

import it.unina.dieti.TestCase;
import it.unina.dieti.TestCaseRunner;
import it.unina.dieti.TestGenerator;
import it.unina.dieti.TestCaseSerialization;


import it.unina.dieti.Extractor;
import it.unina.dieti.OWLAPIExtractor;
import it.unina.dieti.CModExtractor;
import it.unina.dieti.CondModExtractor;
import it.unina.dieti.PreprocPrisMExtractor;
import it.unina.dieti.PrisMExtractor;
import it.unina.dieti.ABoxPreprocessor;
import it.unina.dieti.StatisticsBuilder;


import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;


public class Tests {
    static int nIterations = 400;
    static int nThreads = 8;
    static String folder = "/home/francesco/condModExtractor/testing-dir/";
    static String bioportalGenuineTestLocation = folder + "signatures/bioportal_genuine_test_suite";
    static String bioportalRandomTestLocation = folder + "signatures/bioportal_random_test_suite";
    static String bioportalGenuineOutputLocation = folder + "reports/BIOPORTAL_GENUINE.txt";
    static String bioportalRandomOutputLocation = folder + "reports/BIOPORTAL_RANDOM.txt";
    static String dolceGenuineTestLocation = folder + "signatures/dolce_genuine_test_suite";
    static String dolceRandomTestLocation = folder + "signatures/dolce_random_test_suite";
    static String dolceGenuineOutputLocation = folder + "reports/DOLCE_GENUINE.txt";
    static String dolceRandomOutputLocation = folder + "reports/DOLCE_RANDOM.txt";
    static String diagnosticsOutputLocation = folder + "abox_sizes_after_preproc.txt";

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

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Expected mode.");
            return;
        }

        // Test mode, either GENERATE_SIGNATURES or RUN_EXTRACTORS;
        String mode = args[0];
        OWLOntologyManager manager = OWLManager.createOWLOntologyManager();

        if (mode.equals("PRINT_STATS")) {
            try {
                ArrayList<TestCase> bioportalGenuineTests = TestCaseSerialization.readTestSuite(bioportalGenuineTestLocation);
                ArrayList<TestCase> bioportalRandomTests = TestCaseSerialization.readTestSuite(bioportalRandomTestLocation);
                ArrayList<TestCase> dolceGenuineTests = TestCaseSerialization.readTestSuite(dolceGenuineTestLocation);
                ArrayList<TestCase> dolceRandomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);

                System.out.println("BIOPORTAL GENUINE SIGNATURES");

                for (TestCase t : bioportalGenuineTests) {
                    extractDiagnostics(manager, t, System.out);
                }

                System.out.println("BIOPORTAL RANDOM SIGNATURES");

                for (TestCase t : bioportalRandomTests) {
                    extractDiagnostics(manager, t, System.out);
                }

                System.out.println("DOLCE GENUINE SIGNATURES");

                for (TestCase t : dolceGenuineTests) {
                    extractDiagnostics(manager, t, System.out);
                }

                System.out.println("DOLCE RANDOM SIGNATURES");

                for (TestCase t : dolceRandomTests) {
                    extractDiagnostics(manager, t, System.out);
                }

            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("TEST_ABOX")) {
            if (args.length < 2) {
                System.out.println("Expected index");
                return;
            }
            try {
                int cycleCount = Integer.parseInt(args[1]);
                final int PERIOD_BEFORE_CLEANUP = 500;
                int counterBeforeDeath = PERIOD_BEFORE_CLEANUP;
                ArrayList<TestCase> dolceRandomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);
                TestCase t = dolceRandomTests.get(6);
                Extractor ex = new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);

                OWLOntology ontology = manager.loadOntology(IRI.create(t.getOntologyPath()));

                Set<OWLAxiom> tbox = ontology.getTBoxAxioms(true);
                tbox.addAll(ontology.getRBoxAxioms(true));
                Set<OWLAxiom> abox = ontology.getABoxAxioms(true);

                System.err.println("TBox size: " + tbox.size());
                System.err.println("ABox size: " + abox.size());

                Set<OWLEntity> tboxPreds = new HashSet<>();
                Set<OWLEntity> aboxPreds = new HashSet<>();
                for (OWLAxiom ax : tbox) {
                    for (OWLEntity e : ax.getSignature()) {
                        if (e instanceof OWLObjectProperty || (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing()))) {
                            tboxPreds.add(e);
                        }
                    }
                }
                for (OWLAxiom ax : abox) {
                    for (OWLEntity e : ax.getSignature()) {
                        if (e instanceof OWLObjectProperty || (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing()))) {
                            aboxPreds.add(e);
                        }
                    }
                }

                System.err.println("# predicates in TBox sig: " + tboxPreds.size());
                System.err.println("# predicates in ABox sig: " + aboxPreds.size());

                System.err.println("ABox predicates: ");

                for (OWLEntity e : aboxPreds) {
                    System.err.println("\t" + e.toString());
                }

                tbox.retainAll(abox);
                System.err.println("Final size: " + tbox.size());

                if (true) return;

                Set<OWLEntity> sig = new HashSet<>(ontology.getSignature());

                int goodModulesCount = 0;
                int modulesCount = 0;
                int i = 0;
                Set<OWLEntity> relevantSig = new HashSet<>();
                for (OWLEntity e : sig) {
                    if (e instanceof OWLObjectProperty || (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing()))) {
                        relevantSig.add(e);
                    }
                }
                System.err.println("Relevant sig size: " + relevantSig.size());
                for (OWLEntity e : relevantSig) {
                    if (i < PERIOD_BEFORE_CLEANUP * cycleCount) {
                        i++;
                        continue;
                    }
                    if (counterBeforeDeath <= 0) {
                        break;
                    }

                    i++;
                    counterBeforeDeath--;

                    if (e instanceof OWLObjectProperty) {
                        System.err.println("Running over role: " + e.toString());
                    }
                    else if (e instanceof OWLClass) {
                        System.err.println("Running over concept: " + e.toString());
                    }

                    Set<OWLEntity> signature = new HashSet<>();
                    signature.add(e);
                    PrisM prisMextractor = new PrisM(ontology, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);
                    Set<OWLAxiom> m = prisMextractor.extract(signature);
                    prisMextractor.finishDisposal();
                    modulesCount++;
                    for (OWLAxiom ax : m) {
                        if (ax.isOfType(AxiomType.ABoxAxiomTypes)) {
                            System.err.println("Chi_m over signature: {" + e.toString() + "} produces a ground atom");
                            goodModulesCount++;
                            break;
                        }
                    }
                }
                System.err.println("Number of good modules: " + goodModulesCount + "over a total of: " + modulesCount);
                manager.removeOntology(ontology);
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        } else if (mode.equals("TEST_BONATTI")) {
            try {
                ArrayList<TestCase> dolceRandomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);
                TestCase t = dolceRandomTests.get(6);
/*                Set<OWLEntity> signature = null;
                for (Set<OWLEntity> sig: t.getSignatures()) {
                    signature = sig;
                    break;
                }
*/
                OWLDataFactory factory = OWLManager.getOWLDataFactory();
                Set<OWLEntity> signature = new HashSet<>();
                OWLEntity e1 = factory.getOWLClass(IRI.create("file:///home/francesco/condModExtractor/testing-dir/ontologia-prova.owl#A"));
                signature.add(e1);
                OWLEntity e2 = factory.getOWLNamedIndividual(IRI.create("file:///home/francesco/condModExtractor/testing-dir/ontologia-prova.owl#c"));
                signature.add(e2);

                ArrayList<Extractor> extractors = new ArrayList<>();
                extractors.add(new OWLAPIExtractor(ModuleType.STAR));
                extractors.add(new CondModExtractor(new OWLAPIExtractor(ModuleType.STAR)));
                extractors.add(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
                extractors.add(new CondModExtractor(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads)));
                extractors.add(new PrisMExtractor(InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads));

                //OWLOntology ontology = manager.loadOntology(IRI.create(t.getOntologyPath()));
                OWLOntology ontology = manager.loadOntology(IRI.create("file:///home/francesco/condModExtractor/testing-dir/ontologia-prova.owl"));

                for (OWLEntity e: signature) {
                    if(e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                    if(e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                    if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.err.println("Class:" + e.getIRI());
                }


                for (Extractor ex : extractors) {
                    Set<OWLAxiom> m = ex.runExtractor(manager, ontology, signature);
                    String filename = "/home/francesco/condModExtractor/testing-dir/module-output-" + ex.name() + ".owl";
                    PrintStream p = new PrintStream(filename);
                    for (OWLAxiom ax : m) {
                        p.println(ax.toString());
                    }
                    p.flush();
                    p.close();
                }
                manager.removeOntology(ontology);
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("MODIFY_GENUINE_SIGNATURES")) {
            try {
                ArrayList<TestCase> genuineTests = TestCaseSerialization.readTestSuite(dolceGenuineTestLocation);
                int counter = 0;
                ArrayList<TestCase> newTests = new ArrayList<>();
                for (TestCase t : genuineTests) {
                    if (!(counter == 7 || counter == 8)) newTests.add(t);
                    counter++;
                }
                for (TestCase t : newTests) {
                    System.err.println(t.getOntologyPath());
                }
                TestCaseSerialization.writeTestSuite(dolceGenuineTestLocation, newTests);
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("MODIFY_RANDOM_SIGNATURE")) {
            try {
                String oldDolceRandomSignatureLocation = "/home/francesco/condModExtractor/testing-dir/old-signatures/dolce_random_test_suite";
                ArrayList<TestCase> oldDolceRandomTests = TestCaseSerialization.readTestSuite(oldDolceRandomSignatureLocation);

                TestGenerator gen = new TestGenerator(manager, nIterations);
                gen.generate(bioportalGenuineTestLocation, bioportalRandomTestLocation, dolceGenuineTestLocation, dolceRandomTestLocation);
                ArrayList<TestCase> newDolceRandomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);

                oldDolceRandomTests.set(6, newDolceRandomTests.get(6));
                TestCaseSerialization.writeTestSuite(dolceRandomOutputLocation, oldDolceRandomTests);
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("CHECK_SIGNATURES")) {
            try {
                String oldDolceGenuineSignatureLocation = "/home/francesco/condModExtractor/testing-dir/old-signatures/dolce_genuine_test_suite";
                String oldDolceRandomSignatureLocation = "/home/francesco/condModExtractor/testing-dir/old-signatures/dolce_random_test_suite";

                ArrayList<TestCase> oldDolceGenuineTests = TestCaseSerialization.readTestSuite(oldDolceGenuineSignatureLocation);
                ArrayList<TestCase> newDolceGenuineTests = TestCaseSerialization.readTestSuite(dolceGenuineTestLocation);
                for (int i = 0; i < oldDolceGenuineTests.size(); i++) {
                    if (i == 6) {
                        if (compareTestCases(oldDolceGenuineTests.get(i), newDolceGenuineTests.get(i))) {
                            System.err.println("ERRORE GRAVE at posizione di cambio: " + i);
                        }
                    }
                    else {
                        if (!compareTestCases(oldDolceGenuineTests.get(i), newDolceGenuineTests.get(i))) {
                            System.err.println("ERRORE GRAVE at: " + i);
                        }
                    }
                }

                ArrayList<TestCase> oldDolceRandomTests = TestCaseSerialization.readTestSuite(oldDolceRandomSignatureLocation);
                ArrayList<TestCase> newDolceRandomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);
                System.err.println("old size: " + oldDolceGenuineTests.size() + "\nnew size: " + newDolceRandomTests.size());
                for (int i = 0; i < oldDolceRandomTests.size(); i++) {
                    if (i == 6) {
                        if (compareTestCases(oldDolceRandomTests.get(i), newDolceRandomTests.get(i))) {
                            System.err.println("ERRORE GRAVE at RANDOM posizione di cambio: " + i);
                        }
                    }
                    else {
                        if (!compareTestCases(oldDolceRandomTests.get(i), newDolceRandomTests.get(i))) {
                            System.err.println("ERRORE GRAVE at RANDOM: " + i);
                        }
                    }
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("GENERATE_SIGNATURES")) {
            TestGenerator gen = new TestGenerator(manager, nIterations);
            gen.generate(bioportalGenuineTestLocation, bioportalRandomTestLocation, dolceGenuineTestLocation, dolceRandomTestLocation);

            if (Generals.debug()) {
                try {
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
                catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        else if (mode.equals("DIAGNOSTICS_CMOD")) {
            TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
            try {
                PrintStream p = new PrintStream(diagnosticsOutputLocation);
                p.println("Genuine Diagnostics");
                ArrayList<TestCase> genuineTests = TestCaseSerialization.readTestSuite(dolceGenuineTestLocation);

                runner.runDiagnosticsPrismWQ(genuineTests.get(6), p);
                p.flush();

                p.println("\n\nRandom Diagnostics");
                ArrayList<TestCase> randomTests = TestCaseSerialization.readTestSuite(dolceRandomTestLocation);
                runner.runDiagnosticsPrismWQ(randomTests.get(6), p);
                p.flush();
                p.close();
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        else if (mode.equals("RUN_ALL_TESTS")) {
            if (args.length < 3) {
                System.out.println("Expected test suite (which can be one of: BIOPORTAL-GENUINE, BIOPORTAL-RANDOM, DOLCE-GENUINE, DOLCE-RANDOM) and extractor index.");
                return;
            }
            TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
            String testSuite = args[1];
            int extractorIndex = Integer.parseInt(args[2]);

            if (testSuite.equals("BIOPORTAL-GENUINE")) {
                runTestSet(runner, extractorIndex, bioportalGenuineOutputLocation, bioportalGenuineTestLocation);
            }
            else if (testSuite.equals("BIOPORTAL-RANDOM")) {
                runTestSet(runner, extractorIndex, bioportalRandomOutputLocation, bioportalRandomTestLocation);
            }
            else if (testSuite.equals("DOLCE-GENUINE")) {
                runTestSet(runner, extractorIndex, dolceGenuineOutputLocation, dolceGenuineTestLocation);
            }
            else if (testSuite.equals("DOLCE-RANDOM")) {
                runTestSet(runner, extractorIndex, dolceRandomOutputLocation, dolceRandomTestLocation);
            }
            else {
                System.out.println("Invalid test suite.");
                return;
            }
        }
        else if (mode.equals("RUN_ONE_TEST")) {
            if (args.length < 4) {
                System.out.println("Usage: <test-suite> <test-index> <extractor-index> where test-suite is one of BIOPORTAL-GENUINE, BIOPORTAL-RANDOM, DOLCE-GENUINE, DOLCE-RANDOM");
                return;
            }
            TestCaseRunner runner = new TestCaseRunner(manager, nThreads);
            String testSuite = args[1];
            int testIndex = Integer.parseInt(args[2]);
            int extractorIndex = Integer.parseInt(args[3]);
            if (testSuite.equals("BIOPORTAL-GENUINE")) {
                runTestFromTestSet(runner, extractorIndex, bioportalGenuineOutputLocation, bioportalGenuineTestLocation, testIndex);
            }
            else if (testSuite.equals("BIOPORTAL-RANDOM")) {
                runTestFromTestSet(runner, extractorIndex, bioportalRandomOutputLocation, bioportalRandomTestLocation, testIndex);
            }
            else if (testSuite.equals("DOLCE-GENUINE")) {
                runTestFromTestSet(runner, extractorIndex, dolceGenuineOutputLocation, dolceGenuineTestLocation, testIndex);
            }
            else if (testSuite.equals("DOLCE-RANDOM")) {
                runTestFromTestSet(runner, extractorIndex, dolceRandomOutputLocation, dolceRandomTestLocation, testIndex);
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

    static void runTestSet(TestCaseRunner runner, int extractorIndex, String outputLocation, String testSuiteLocation) {
        try {
            FileOutputStream output = new FileOutputStream(outputLocation);
            ArrayList<TestCase> tests = TestCaseSerialization.readTestSuite(testSuiteLocation);

            for (TestCase test : tests) {
                runner.run(test, extractorIndex, output);
            }
            output.flush();
            output.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void runTestFromTestSet(TestCaseRunner runner, int extractorIndex, String outputLocation, String testSuiteLocation, int index) {
        try {
            FileOutputStream output = new FileOutputStream(outputLocation, true);
            ArrayList<TestCase> tests = TestCaseSerialization.readTestSuite(testSuiteLocation);

            TestCase test = tests.get(index);
            runner.run(test, extractorIndex, output);
            output.flush();
            output.close();
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
