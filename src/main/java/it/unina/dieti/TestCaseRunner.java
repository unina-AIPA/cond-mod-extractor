package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.model.IRI;

import java.util.Collection;

import java.util.Iterator;


import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import it.unina.dieti.Extractor;
import it.unina.dieti.TBSExtractor;
import it.unina.dieti.CModExtractor;
import it.unina.dieti.CondModExtractor;
import it.unina.dieti.PreprocPrisMExtractor;

import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.io.OutputStream;
import java.io.PrintStream;
import it.unina.dieti.StatisticsBuilder;

public class TestCaseRunner {
    int nThreads;
    OWLOntologyManager manager;


    public TestCaseRunner(OWLOntologyManager manager, int nThreads) {
        this.nThreads = nThreads;
        this.manager = manager;
    }

    private void runExtractors(TestCase testDef, OutputStream out, ArrayList<Extractor> extractors) throws OWLOntologyCreationException {
        if (extractors.isEmpty()) return;

        OWLOntology ontology = manager.loadOntology(IRI.create(testDef.getOntologyPath()));
        int counter = 0;

        ArrayList<StatisticsBuilder> sizeStatistics = new ArrayList<>(extractors.size());
        ArrayList<StatisticsBuilder> timeStatistics = new ArrayList<>(extractors.size());

        for (int i = 0; i < extractors.size(); i++) {
            sizeStatistics.add(new StatisticsBuilder());
            timeStatistics.add(new StatisticsBuilder());
        }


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

        if (Generals.debug()) {
            System.err.println("Running test case for ontology: " + testDef.getOntologyPath());
        }

        for (Set<OWLEntity> signature: testDef.getSignatures()){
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
                for (int i = 0; i < extractors.size(); i++) {
                    if (Generals.debug()) {
                        System.err.println("Running " + extractors.get(i).name());
                    }

                    t0 = System.currentTimeMillis();
                    size = logicalAxioms(extractors.get(i).runExtractor(manager, ontology, signature)).size();
                    t1 = System.currentTimeMillis();
                    sizeStatistics.get(i).addData(size);
                    timeStatistics.get(i).addData(t1 - t0);
                }
            } catch (Exception e) {
                counter--;
                System.out.println("\nCATCHED EXCEPTION\n");
                e.printStackTrace();
            }
        }
        manager.removeOntology(ontology);

        if (Generals.debug()) {
            System.err.println("Printing statistics");
        }

        t0 = System.currentTimeMillis();

        // Print statistics
        PrintStream p = new PrintStream(out);
        p.println("\nSTATISTICS FOR " + testDef.getOntologyPath());
        p.println("Signature statistics:\n");
        p.println("\tSignature Length: " + sigLen.computeStatistics().toString());
        p.println("\tConcept count: " + sigConcepts.computeStatistics().toString());
        p.println("\tRole count: " + sigRoles.computeStatistics().toString());
        p.println("\tIndividuals count: " + sigIndividuals.computeStatistics().toString());
        p.println("Extractors statistics:\n");

        ArrayList<StatisticsBuilder.Statistics> sizeResults = new ArrayList<>(extractors.size());
        for (StatisticsBuilder sizeStat : sizeStatistics) {
            sizeResults.add(sizeStat.computeStatistics());
        }

        for (int i = 0; i < extractors.size(); i++) {
            p.println("\t" + extractors.get(i).name() + " SIZE: " + sizeResults.get(i).toString());
        }

        p.println("\n");


        ArrayList<StatisticsBuilder.Statistics> timeResults = new ArrayList<>(extractors.size());
        for (StatisticsBuilder timeStat : timeStatistics) {
            timeResults.add(timeStat.computeStatistics());
        }

        for (int i = 0; i < extractors.size(); i++) {
            p.println("\t" + extractors.get(i).name() + " TIME: " + timeResults.get(i).toString());
        }

        p.println("\n");

        p.print("\tLATEX FORMAT: ");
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
        t1 = System.currentTimeMillis();

        if (Generals.debug()) {
            System.err.println("Statistics finished. It took: " + (t1 - t0) + " ms");
        }
    }

    public void run(TestCase testDef, OutputStream out) throws OWLOntologyCreationException {
        ArrayList<Extractor> extractors = new ArrayList<>();
        extractors.add(new TBSExtractor());
        extractors.add(new CModExtractor());
        extractors.add(new CondModExtractor(new TBSExtractor()));
        if (testDef.withPrism()) {
            extractors.add(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
            extractors.add(new PreprocPrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads));
            extractors.add(new CondModExtractor(new PrisMExtractor(InseparabilityRelation.MODEL_INSEPARABILITY, nThreads)));
            extractors.add(new PrisMExtractor(InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads));
        }
        runExtractors(testDef, out, extractors);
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
