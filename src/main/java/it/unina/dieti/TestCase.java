package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.model.IRI;

import java.util.Collection;

import java.util.Iterator;

import org.semanticweb.HermiT.Configuration;
import org.semanticweb.HermiT.model.Atom;
import org.semanticweb.HermiT.model.DLClause;
import org.semanticweb.HermiT.model.DLOntology;
import org.semanticweb.HermiT.structural.OWLClausification;
import org.semanticweb.owlapi.model.OWLAxiom;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLDataPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLDataPropertyRangeAxiom;
import org.semanticweb.owlapi.model.OWLDifferentIndividualsAxiom;
import org.semanticweb.owlapi.model.OWLIndividualAxiom;
import org.semanticweb.owlapi.model.OWLNegativeDataPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLNegativeObjectPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.OWLSameIndividualAxiom;
import org.semanticweb.owlapi.model.OWLSubPropertyChainOfAxiom;
import org.semanticweb.owlapi.model.OWLTransitiveObjectPropertyAxiom;
import uk.ac.ox.cs.pagoda.approx.RLPlusOntology;
import uk.ac.ox.cs.pagoda.constraints.NullaryBottom;
import uk.ac.ox.cs.pagoda.owl.OWLHelper;
import uk.ac.ox.cs.prism.RedundantAxiomRepairer;

import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;



import java.util.Set;
import java.util.HashSet;
import java.io.Serializable;

// A TestCase is a pair (O, S) where O is an ontology
// and S is a list of signatures we want to extract modules w.r.t.
public class TestCase implements Serializable {
    // Ontology
    String ontologyPath;
    // Signatures we extract the module with respect to
    Set<Set<OWLEntity>> signatures;

    // Whether we also need to run prism tests
    boolean withPrism;

    public TestCase(String ontologyPath, Set<Set<OWLEntity>> signatures, boolean withPrism) {
        this.ontologyPath = ontologyPath;
        this.signatures = signatures;
        this.withPrism = withPrism;
    }

    public void run(OWLOntologyManager manager, int nThreads) throws OWLOntologyCreationException {
        OWLOntology ontology = manager.loadOntology(IRI.create(ontologyPath));
        int counter = 0;
        for (Set<OWLEntity> signature: signatures){
            if(Generals.debug()){
                System.err.println("# run number "+ counter++);
                for (OWLEntity e: signature) {
                    if(e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                    if(e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                    if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.err.println("Class:" + e.getIRI());
                }
            }

            try {
                condModTest(ontology, signature);
                if (withPrism) {
                    prismFullKBTest(ontology, signature, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);
                    prismFilteredKBTest(ontology, signature, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);
                    prismFullKBTest(ontology, signature, InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads);
                }
            } catch (Exception e) {
                //reloadOntology();
                counter--;
                System.out.println("\nCATCHED EXCEPTION\n");
            }
        }

        //printStatistics();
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


    private long condModTest(OWLOntology ontology, Set<OWLEntity> signature) {
        OWLOntologyManager manager = ontology.getOWLOntologyManager();
        it.unina.dieti.SyntacticLocalityModuleExtractor condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, ontology, ModuleType.STAR);
        long size = logicalAxioms(condLocalityExtractor.extract(signature)).size();
        return size;
    }

    private Set<OWLAxiom> preprocessABox(OWLOntology ontology, Set<OWLEntity> signature) {
        Set<OWLAxiom> ret = new HashSet<>();
        Set<OWLEntity> currSig = signature;
        Set<OWLAxiom> originalABox = ontology.getABoxAxioms();
        boolean keepGoing = true;
        while(keepGoing) {
            // Update current signature
            for (OWLAxiom ax : ret) {
                currSig.addAll(ax.getSignature());
            }
            // Try adding new relevant axioms
            keepGoing = false;
            for (OWLAxiom ax : originalABox) {
                Set<OWLEntity> axiomSig = ax.getSignature();
                axiomSig.retainAll(currSig);
                if (!axiomSig.isEmpty()) {
                    originalABox.remove(ax);
                    ret.add(ax);
                    keepGoing = true;
                }
            }
        }
        return ret;
    }

    private Set<OWLAxiom> normalisedTBoxAxioms(OWLOntology ontology) {
        RLPlusOntology owlOntology = new RLPlusOntology();
        owlOntology.load(ontology, new NullaryBottom());
        owlOntology.simplify();
        return clausifyAndTurnToAxioms(owlOntology.getTBox());
    }

    private Set<OWLAxiom> clausifyAndTurnToAxioms(OWLOntology ontology) {
        OWLClausification clausifier = new OWLClausification(new Configuration());
        OWLOntology filteredOntology = null;
        OWLOntologyManager manager = ontology.getOWLOntologyManager();

        try {
            filteredOntology = manager.createOntology();
        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
        }

        Set<OWLAxiom> ret = new HashSet<>();
        Iterator it = ontology.getImportsClosure().iterator();

        Iterator axiomsIt;
        while(it.hasNext()) {
            OWLOntology onto = (OWLOntology)it.next();
            axiomsIt = onto.getAxioms().iterator();

            while(axiomsIt.hasNext()) {
                OWLAxiom axiom = (OWLAxiom)axiomsIt.next();
                if (axiom instanceof OWLTransitiveObjectPropertyAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLSubPropertyChainOfAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLSameIndividualAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLDifferentIndividualsAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLNegativeObjectPropertyAssertionAxiom) {
                    ret.add(axiom);
                } else if (!(axiom instanceof OWLNegativeDataPropertyAssertionAxiom) && !(axiom instanceof OWLDataPropertyAssertionAxiom) && !(axiom instanceof OWLDataPropertyRangeAxiom)) {
                    manager.addAxiom(filteredOntology, axiom);
                }
            }
        }

        DLOntology dlOntology = (DLOntology)clausifier.preprocessAndClausify(filteredOntology, (Collection)null)[1];
        clausifier = null;
        OWLDataFactory factory = ontology.getOWLOntologyManager().getOWLDataFactory();
        Iterator clausesIt = dlOntology.getDLClauses().iterator();

        while(clausesIt.hasNext()) {
            DLClause clause = (DLClause)clausesIt.next();
            ret.add(RedundantAxiomRepairer.repair(OWLHelper.getOWLAxiom(ontology, clause), factory));
        }

        Iterator positiveFactsIt = dlOntology.getPositiveFacts().iterator();

        while(positiveFactsIt.hasNext()) {
            Atom atom = (Atom)positiveFactsIt.next();
            OWLIndividualAxiom axiom;
            if ((axiom = OWLHelper.getABoxAssertion(manager.getOWLDataFactory(), atom)) != null) {
                ret.add(axiom);
            }
        }

        return ret;
    }

    private long prismFullKBTest(OWLOntology ontology, Set<OWLEntity> signature, InseparabilityRelation rel, int nThreads) throws OWLOntologyCreationException {
        Set<OWLAxiom> normalisedAxioms = normalisedTBoxAxioms(ontology);
        // Add ABox
        normalisedAxioms.addAll(ontology.getABoxAxioms(true));
        // Make normalised ontology
        String ontology_iri = ontology.getOWLOntologyManager().getOntologyDocumentIRI(ontology).toString().replace("<","").replace(">", "");
        OWLOntology normalisedOntology = ontology.getOWLOntologyManager().createOntology(normalisedAxioms, IRI.create(ontology_iri.replace(".owl", "_normalised.owl")));

        Set<OWLEntity> signatureWithoutIndividuals = new HashSet<>();
        for(OWLEntity e : signature) {
            if (!(e instanceof OWLNamedIndividual)) {
                signatureWithoutIndividuals.add(e);
            }
        }

        PrisM prisMextractor = new PrisM(normalisedOntology, rel, nThreads);
        long size = logicalAxioms(prisMextractor.extract(signatureWithoutIndividuals)).size();
        prisMextractor.finishDisposal();
        return size;
    }

    private long prismFilteredKBTest(OWLOntology ontology, Set<OWLEntity> signature, InseparabilityRelation rel, int nThreads) throws OWLOntologyCreationException {
        Set<OWLAxiom> normalisedAxioms = normalisedTBoxAxioms(ontology);
        // Add preprocessed ABox
        Set<OWLAxiom> preprocessedABox = preprocessABox(ontology, signature);
        normalisedAxioms.addAll(preprocessedABox);
        // Make normalised ontology
        String ontology_iri = ontology.getOWLOntologyManager().getOntologyDocumentIRI(ontology).toString().replace("<","").replace(">", "");
        OWLOntology normalisedOntology = ontology.getOWLOntologyManager().createOntology(normalisedAxioms, IRI.create(ontology_iri.replace(".owl", "_filtered_normalised.owl")));

        Set<OWLEntity> signatureWithoutIndividuals = new HashSet<>();
        for(OWLEntity e : signature) {
            if (!(e instanceof OWLNamedIndividual)) {
                signatureWithoutIndividuals.add(e);
            }
        }

        PrisM prisMextractor = new PrisM(normalisedOntology, rel, nThreads);
        long size = logicalAxioms(prisMextractor.extract(signatureWithoutIndividuals)).size();
        prisMextractor.finishDisposal();
        return size;
    }
}
