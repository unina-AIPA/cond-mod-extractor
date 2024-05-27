package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.model.IRI;

import java.util.Collection;

import java.util.Iterator;


import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;

import java.util.Set;
import java.util.HashSet;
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

    public void run(TestCase testDef, OutputStream out) throws OWLOntologyCreationException {
        OWLOntology ontology = manager.loadOntology(IRI.create(testDef.getOntologyPath()));
        int counter = 0;
        StatisticsBuilder tbsSize = new StatisticsBuilder();
        StatisticsBuilder tbsTime = new StatisticsBuilder();
        StatisticsBuilder condModSize = new StatisticsBuilder();
        StatisticsBuilder condModTime = new StatisticsBuilder();
        StatisticsBuilder prism1Size = new StatisticsBuilder();
        StatisticsBuilder prism1Time = new StatisticsBuilder();
        StatisticsBuilder prism2Size = new StatisticsBuilder();
        StatisticsBuilder prism2Time = new StatisticsBuilder();
        StatisticsBuilder prism3Size = new StatisticsBuilder();
        StatisticsBuilder prism3Time = new StatisticsBuilder();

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
                if (Generals.debug()) {
                    System.err.println("Running TopBottomStar");
                }
                t0 = System.currentTimeMillis();
                size = topBottomTest(ontology, signature);
                t1 = System.currentTimeMillis();
                tbsSize.addData(size);
                tbsTime.addData(t1 - t0);

                if (Generals.debug()) {
                    System.err.println("Running cMod*");
                }
                t0 = System.currentTimeMillis();
                size = condModTest(ontology, signature);
                t1 = System.currentTimeMillis();
                condModSize.addData(size);
                condModTime.addData(t1 - t0);

                if (testDef.withPrism()) {
                    if (Generals.debug()) {
                        System.err.println("Running Chi_M with original KB");
                    }
                    t0 = System.currentTimeMillis();
                    size = prismTest(ontology, signature, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads, false);
                    t1 = System.currentTimeMillis();
                    prism1Size.addData(size);
                    prism1Time.addData(t1 - t0);

                    if (Generals.debug()) {
                        System.err.println("Running Chi_M with preprocessed KB");
                    }
                    t0 = System.currentTimeMillis();
                    size = prismTest(ontology, signature, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads, true);
                    t1 = System.currentTimeMillis();
                    prism2Size.addData(size);
                    prism2Time.addData(t1 - t0);


                    if (Generals.debug()) {
                        System.err.println("Running Chi_WQ with original KB");
                    }
                    t0 = System.currentTimeMillis();
                    size = prismTest(ontology, signature, InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads, false);
                    t1 = System.currentTimeMillis();
                    prism3Size.addData(size);
                    prism3Time.addData(t1 - t0);

                }
            } catch (Exception e) {
                counter--;
                System.out.println("\nCATCHED EXCEPTION\n");
                e.printStackTrace();
            }
        }
        manager.removeOntology(ontology);

        // Print statistics
        PrintStream p = new PrintStream(out);
        p.println("\nSTATISTICS FOR " + testDef.getOntologyPath());
        p.println("Signature statistics:\n");
        p.println("\tSignature Length: " + sigLen.computeStatistics().toString());
        p.println("\tConcept count: " + sigConcepts.computeStatistics().toString());
        p.println("\tRole count: " + sigRoles.computeStatistics().toString());
        p.println("\tIndividuals count: " + sigIndividuals.computeStatistics().toString());
        p.println("Extractors statistics:\n");

        StatisticsBuilder.Statistics tbsSizeStat = tbsSize.computeStatistics();
        StatisticsBuilder.Statistics condModSizeStat = condModSize.computeStatistics();
        StatisticsBuilder.Statistics prism1SizeStat = null;
        StatisticsBuilder.Statistics prism2SizeStat = null;
        StatisticsBuilder.Statistics prism3SizeStat = null;
        if (testDef.withPrism()) {
            prism1SizeStat = prism1Size.computeStatistics();
            prism2SizeStat = prism2Size.computeStatistics();
            prism3SizeStat = prism3Size.computeStatistics();
            prism3SizeStat = prism3Size.computeStatistics();
        }
        p.println("\tSTAR SIZE: " + tbsSizeStat.toString());
        p.println("\tCSTAR SIZE: " + condModSizeStat.toString());
        if (testDef.withPrism()) {
            p.println("\tPRISM CHI_M FULL KB SIZE: " + prism1SizeStat.toString());
            p.println("\tPRISM CHI_M PREPROC KB SIZE: " + prism2SizeStat.toString());
            p.println("\tPRISM CHI_WQ FULL KB SIZE: " + prism3SizeStat.toString());
        }

        p.println("\n");

        StatisticsBuilder.Statistics tbsTimeStat = tbsTime.computeStatistics();
        StatisticsBuilder.Statistics condModTimeStat = condModTime.computeStatistics();
        StatisticsBuilder.Statistics prism1TimeStat = null;
        StatisticsBuilder.Statistics prism2TimeStat = null;
        StatisticsBuilder.Statistics prism3TimeStat = null;
        if (testDef.withPrism()) {
            prism1TimeStat = prism1Time.computeStatistics();
            prism2TimeStat = prism2Time.computeStatistics();
            prism3TimeStat = prism3Time.computeStatistics();
            prism3TimeStat = prism3Time.computeStatistics();
        }
        p.println("\tSTAR TIME: " + tbsTimeStat.toString());
        p.println("\tCSTAR TIME: " + condModTimeStat.toString());
        if (testDef.withPrism()) {
            p.println("\tPRISM CHI_M ORIGINAL KB TIME: " + prism1TimeStat.toString());
            p.println("\tPRISM CHI_M PREPROC KB TIME: " + prism2TimeStat.toString());
            p.println("\tPRISM CHI_WQ ORIGINAL KB TIME: " + prism3TimeStat.toString());
        }

        p.println("\tLATEX FORMAT: " + tbsSizeStat.latexPrint() + " & " + condModSizeStat.latexPrint());
        if (testDef.withPrism()) {
            p.println(" & " + prism1SizeStat.latexPrint() + " & " + prism2SizeStat.latexPrint() + " & " + prism3SizeStat.latexPrint());
        }
        p.println("\\\\ & " + tbsTimeStat.latexPrint() + " & " + condModTimeStat.latexPrint());
        if (testDef.withPrism()) {
            p.println(" & " + prism1TimeStat.latexPrint() + " & " + prism2TimeStat.latexPrint() + " & " + prism3TimeStat.latexPrint());
        }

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

    private long topBottomTest(OWLOntology ontology, Set<OWLEntity> signature) {
        SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, ontology, ModuleType.STAR, 1);
        long size = logicalAxioms(localityExtractor.extract(signature)).size();
        return size;
    }


    private long condModTest(OWLOntology ontology, Set<OWLEntity> signature) {
        it.unina.dieti.SyntacticLocalityModuleExtractor condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, ontology, ModuleType.STAR);
        long size = logicalAxioms(condLocalityExtractor.extract(signature)).size();
        return size;
    }

    private Set<OWLAxiom> preprocessABox(OWLOntology ontology, Set<OWLEntity> signature) {
        Set<OWLAxiom> ABox = ontology.getABoxAxioms(true);
        Set<OWLAxiom> ABoxModule = new HashSet<>();
        Set<OWLEntity> currSig = signature;
        // helper register
        Set<OWLAxiom> tmp = new HashSet<>();
        boolean keepGoing;
        do {
            keepGoing = false;
            for (OWLAxiom ax : ABox) {
                Set<OWLNamedIndividual> axiomSig = ax.getIndividualsInSignature();
                axiomSig.retainAll(currSig);
                if (!axiomSig.isEmpty()) {
                    // Add ax to tmp, so that we remember to remove it later from the ABox
                    // this prevents concurrent access exceptions, we can't modify ABox
                    // while we are iterating on it.
                    tmp.add(ax);
                    ABoxModule.add(ax);
                    currSig.addAll(axiomSig);
                    keepGoing = true;
                }
            }
            for (OWLAxiom ax : tmp) {
                ABox.remove(ax);
            }
            tmp.clear();
        } while (keepGoing);
        return ABoxModule;
    }

    private long prismTest(OWLOntology ontology, Set<OWLEntity> signature, InseparabilityRelation rel, int nThreads, boolean preprocessABox) throws OWLOntologyCreationException {
        OWLOntology ont = ontology;
        if (preprocessABox) {
            Set<OWLAxiom> modifiedOntologyAxioms = ontology.getTBoxAxioms(true);
            modifiedOntologyAxioms.addAll(ontology.getRBoxAxioms(true));
            // Add preprocessed ABox
            Set<OWLAxiom> preprocessedABox = preprocessABox(ontology, signature);
            modifiedOntologyAxioms.addAll(preprocessedABox);
            // Make normalised ontology
            String ontologyIRI = manager.getOntologyDocumentIRI(ontology).toString().replace("<","").replace(">", "");
            OWLOntology modifiedOntology = manager.createOntology(modifiedOntologyAxioms, IRI.create(ontologyIRI.replace(".owl", "_filtered_normalised.owl")));
            ont = modifiedOntology;
        }

        Set<OWLEntity> signatureWithoutIndividuals = new HashSet<>();
        for(OWLEntity e : signature) {
            if (!(e instanceof OWLNamedIndividual)) {
                signatureWithoutIndividuals.add(e);
            }
        }

        PrisM prisMextractor = new PrisM(ont, rel, nThreads);
        long size = logicalAxioms(prisMextractor.extract(signatureWithoutIndividuals)).size();
        prisMextractor.finishDisposal();

        // Clean the modified Ontology
        if (preprocessABox) {
            manager.removeOntology(ont);
        }
        return size;
    }
}
