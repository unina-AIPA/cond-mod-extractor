package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.model.IRI;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;

import java.util.Collection;

import java.util.Iterator;


import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import it.unina.dieti.Extractor;
import it.unina.dieti.OWLAPIExtractor;
import it.unina.dieti.CModExtractor;
import it.unina.dieti.CondModExtractor;
import it.unina.dieti.PreprocPrisMExtractor;
import it.unina.dieti.PrisMExtractor;
import it.unina.dieti.ABoxPreprocessor;

import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.io.OutputStream;
import java.io.PrintStream;
import it.unina.dieti.StatisticsBuilder;

public class TestCaseRunner {
    ArrayList<Extractor> extractors;
    OWLOntologyManager globalManager;
    int nThreads;


    public TestCaseRunner(OWLOntologyManager globalManager, int nThreads) {
        this.globalManager = globalManager;
        this.nThreads = nThreads;
        this.extractors = new ArrayList<>();
        extractors.add(new OWLAPIExtractor(ModuleType.STAR));
        extractors.add(new CModExtractor());
        extractors.add(new CondModExtractor(new OWLAPIExtractor(ModuleType.STAR)));
        extractors.add(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
        extractors.add(new PreprocPrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
        extractors.add(new CondModExtractor(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads)));
        extractors.add(new PrisMExtractor(InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads));
        extractors.add(new OWLAPIExtractor(ModuleType.BOT));
        extractors.add(new CondModExtractor(new OWLAPIExtractor(ModuleType.BOT)));
    }

    private void runExtractor(TestCase testDef, OutputStream out, Extractor extractor) throws OWLOntologyCreationException {
        if (extractors.isEmpty()) return;

        //OWLOntology ontology = manager.loadOntology(IRI.create(testDef.getOntologyPath()));
        int counter = 0;

        StatisticsBuilder sizeStatistics = new StatisticsBuilder();
        StatisticsBuilder timeStatistics = new StatisticsBuilder();


        StatisticsBuilder sigLen = new StatisticsBuilder();
        StatisticsBuilder sigConcepts = new StatisticsBuilder();
        StatisticsBuilder sigRoles = new StatisticsBuilder();
        StatisticsBuilder sigIndividuals = new StatisticsBuilder();

        if (Generals.debug()) {
            System.err.println("Starting tests");
        }

        long size;
        long t0, t1;

        long conceptCount;
        long roleCount;
        long individualCount;

        PrintStream p = new PrintStream(out);

        if (Generals.debug()) {
            System.err.println("Extractor " + extractor.name() + ". Running test case for ontology: " + testDef.getOntologyPath());
        }

        OWLOntologyManager manager = null;
        OWLOntology ontology = null;
        for (Set<OWLEntity> signature: testDef.getSignatures()){
           // Recreate ontology manager to avoid memory leaks with module extractors
            if (manager != null) {
                manager.removeOntology(ontology);
                ontology = null;
                manager = null;
            }
            manager = OWLManager.createOWLOntologyManager();
            ontology = manager.loadOntology(IRI.create(testDef.getOntologyPath()));

            if(Generals.debug()){
                System.err.println("# run number "+ counter++);
                for (OWLEntity e: signature) {
                    if(e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                    if(e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                    if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.err.println("Class:" + e.getIRI());
                }
            }

            // Signature statistics
            sigLen.addData(signature.size());

            conceptCount = 0;
            roleCount = 0;
            individualCount = 0;
            for (OWLEntity e : signature) {
                if (e instanceof OWLNamedIndividual) individualCount++;
                if (e instanceof OWLObjectProperty) roleCount++;
                if (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) conceptCount++;
            }
            sigConcepts.addData(conceptCount);
            sigRoles.addData(roleCount);
            sigIndividuals.addData(individualCount);

            try {
                if (Generals.debug()) {
                    System.err.println("Running extractor: " + extractor.name());
                }

                t0 = System.currentTimeMillis();
                Set<OWLAxiom> m = extractor.runExtractor(manager, ontology, signature);
                size = logicalAxioms(m).size();
                t1 = System.currentTimeMillis();
                sizeStatistics.addData(size);
                timeStatistics.addData(t1 - t0);
            } catch (Exception e) {
                counter--;
                System.err.println("\nCATCHED EXCEPTION\n");
                p.println("\nCAUGHT EXCEPTION\n");
                e.printStackTrace();
            }
        }
        //manager.removeOntology(ontology);

        if (Generals.debug()) {
            System.err.println("Printing statistics");
        }

        // Print statistics
        p.println("\nSTATISTICS FOR " + testDef.getOntologyPath());
        p.println("Signature statistics:\n");
        p.println("\tSignature Length: " + sigLen.computeStatistics().toString());
        p.println("\tConcept count: " + sigConcepts.computeStatistics().toString());
        p.println("\tRole count: " + sigRoles.computeStatistics().toString());
        p.println("\tIndividuals count: " + sigIndividuals.computeStatistics().toString());
        p.println("Extractors statistics:\n");

        StatisticsBuilder.Statistics sizeResults = sizeStatistics.computeStatistics();
        p.println("\t" + extractor.name() + " SIZE: " + sizeResults.toString());

        p.println("\n");


        StatisticsBuilder.Statistics timeResults = timeStatistics.computeStatistics();
        p.println("\t" + extractor.name() + " TIME: " + timeResults.toString());

        p.println("\n");

        /*p.print("\tLATEX FORMAT: ");
        for (int i = 0; i < extractors.size(); i++) {
            if (i > 0) {
                p.print(" & ");
            }
            p.print(sizeResults.get(i).latexPrint());
        }

        p.print("\\\\ & ");
        for (int i = 0; i < extractors.size(); i++) {
            if (i > 0) {
                p.print(" & ");
            }
            p.print(timeResults.get(i).latexPrint());
        }
        */
    }

    public void run(TestCase testDef, int extractorIndex, OutputStream out) throws OWLOntologyCreationException {
        Extractor extractor = extractors.get(extractorIndex);
        runExtractor(testDef, out, extractor);
    }

    /*public void runDiagnosticsCMod(TestCase testDef, PrintStream p) throws OWLOntologyCreationException {
        OWLOntology ontology = manager.loadOntology(IRI.create(testDef.getOntologyPath()));
        p.println("Statistics ABox for ontology: " + testDef.getOntologyPath());
        Extractor ex = new CondModExtractor(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
        StatisticsBuilder aboxSizeStat = new StatisticsBuilder();
        for (Set<OWLEntity> signature: testDef.signatures) {
            int aboxSize = logicalAxioms(ABoxPreprocessor.preprocessABox(ontology, signature)).size();
            p.println("\tABox Size after preproc: " + aboxSize);
            aboxSizeStat.addData(aboxSize);
        }
        Statistics aboxSize = aboxSizeStat.computeStatistics();
        p.println("\tABox Size after preproc statistics: " + aboxSize.toString());
        p.flush();
        manager.removeOntology(ontology);
    }*/

    public void runDiagnosticsPrismWQ(TestCase testDef, PrintStream p) throws OWLOntologyCreationException {
        OWLOntology ontology = globalManager.loadOntology(IRI.create(testDef.getOntologyPath()));
        p.println("Statistics for ontology: " + testDef.getOntologyPath());
        Extractor ex = new PrisMExtractor(InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads);
        int counter = 0;
        for (Set<OWLEntity> signature : testDef.getSignatures()) {
            counter++;
            if (counter > 10) break;

            Set<OWLAxiom> m = ex.runExtractor(globalManager, ontology, signature);
            p.println("\tSignature:");
            p.println("\t\tSize: " + signature.size());
            p.println("\t\t\tConcepts: ");
            for (OWLEntity symbol : signature) {
                if (symbol instanceof OWLClass) {
                    p.println("\t\t" + symbol.toString());
                }
            }
            p.println("\t\t\tRoles: ");
            for (OWLEntity symbol : signature) {
                if (symbol instanceof OWLObjectProperty) {
                    p.println("\t\t" + symbol.toString());
                }
            }
            p.println("\t\t\tNamed Individuals: ");
            for (OWLEntity symbol : signature) {
                if (symbol instanceof OWLNamedIndividual) {
                    p.println("\t\t" + symbol.toString());
                }
            }
            p.println("\n\n");
            p.println("\tABox: ");
            for (OWLAxiom ax : m) {
                if (ax.isOfType(AxiomType.ABoxAxiomTypes)) {
                    p.println("\t\t" + ax.toString());
                }
            }
            p.println("\tTBox: ");
            for (OWLAxiom ax : m) {
                if (ax.isOfType(AxiomType.TBoxAxiomTypes) || ax.isOfType(AxiomType.RBoxAxiomTypes)) {
                    p.println("\t\t" + ax.toString());
                }
            }
        }
        globalManager.removeOntology(ontology);
    }

    private static Set<OWLAxiom> logicalAxioms(Set<OWLAxiom> axioms) {
        Set<OWLAxiom> logicalAxioms = new HashSet<>();
        for (OWLAxiom axiom : axioms) {
            if (axiom.isOfType(AxiomType.TBoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.ABoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.RBoxAxiomTypes)) {
                logicalAxioms.add(axiom);
            }
        }

        return logicalAxioms;
    }
}
