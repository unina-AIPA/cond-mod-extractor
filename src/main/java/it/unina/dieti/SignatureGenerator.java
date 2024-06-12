package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Random;

public class SignatureGenerator {
    private int nIterations;

    public SignatureGenerator(int nIterations) {
        this.nIterations = nIterations;
    }

    // Filter only Concepts (except OWLThing and OWLNothing), roles and named individuals in a given signature
    private Set<OWLEntity> getRelevantEntitiesInSignature(Set<OWLEntity> sig) {
        Set<OWLEntity> filteredSig = new HashSet<OWLEntity>();
        for (OWLEntity e : sig)
            if (e instanceof OWLObjectProperty || e instanceof OWLNamedIndividual ||
                    (e instanceof OWLClass && !(((OWLClass) e).isOWLThing() || ((OWLClass) e).isOWLNothing())))
                filteredSig.add(e);
        return filteredSig;
    }

    private OWLAxiom[] indexAxioms(Set<OWLAxiom> axioms){
        OWLAxiom[] ret = new OWLAxiom[axioms.size()];
        int counter = 0;
        for (OWLAxiom ax : axioms)
            if (getRelevantEntitiesInSignature(ax.getSignature()).size()>1)
                ret[counter++] = ax;
        return ret;
    }

    private Set<OWLAxiom> selectAxioms(OWLOntology ontology){
        if (Generals.debug()) {
            System.err.println("DEBUG selectAxioms, ontology.getAxioms().size() = " + ontology.getAxioms().size());
            int tboxSize = 0;
            int aboxSize = 0;
            for (OWLAxiom ax : ontology.getAxioms()) {
                System.err.println("DEBUG assioma: " + ax.toString());
                for (OWLEntity e : ax.getSignature()) {
                    System.err.println("\tDEBUG oggetto: " + e.getClass().getName() + " vale: " + e.toString());
                }
                if (ax.isOfType(AxiomType.TBoxAxiomTypes) || ax.isOfType(AxiomType.RBoxAxiomTypes)) {
                    tboxSize++;
                }
                else if (ax.isOfType(AxiomType.ABoxAxiomTypes)) {
                    aboxSize++;
                }
            }
            System.err.println("DEBUG TBox size: " + tboxSize + "\nDEBUG ABox size: " + aboxSize);
        }
        Set<OWLAxiom> axioms = new HashSet<OWLAxiom>();
        for (OWLAxiom ax : ontology.getAxioms())
            if (getRelevantEntitiesInSignature(ax.getSignature()).size() > 1)
                axioms.add(ax);
        if (Generals.debug()) {
            System.err.println("DEBUG selectAxioms, axioms.size() = " + axioms.size());
        }
        if (axioms.size() > nIterations){
            OWLAxiom[] axiomsIndexing = indexAxioms(axioms);
            axioms.clear();
            Random r = new Random();
            int counter = 0;
            while (counter < nIterations){
                int i = r.nextInt(axiomsIndexing.length);
                OWLAxiom ax = axiomsIndexing[i];
                if (ax != null){
                    // Sembra inutile questo check, perché gli assiomi presi in axiomIndexing
                    // sono tutti con la segnatura rilevante di dimensione almeno 2 (vedi riga 52)
                    if (getRelevantEntitiesInSignature(ax.getSignature()).size() < 2){
                        axiomsIndexing[i] = null;
                    }
                    else{
                        axioms.add(ax);
                        axiomsIndexing[i] = null;
                        counter++;
                    }
                }
            }
        }
        return axioms;
    }


    private int computeBound(OWLOntology ontology, double ratio){
        return  (int) Math.ceil(ontology.getSignature().size()*ratio);

    }

    protected Set<OWLEntity> selectRandomSignature(OWLOntology ontology, int bound){
        Set<OWLEntity> selected = new HashSet<OWLEntity>();
        Set<OWLEntity> rootSignature=ontology.getSignature();
        Random r = new Random();
        Set<OWLEntity> es = getRelevantEntitiesInSignature(rootSignature);
        double threshold=((double)bound)/es.size();
        for (OWLEntity e : es) {
            if (r.nextDouble() < threshold){//0.1% of the signature
                selected.add(e);
            }
        }
        return selected;
    }

    private boolean alreadyEncountered(Set<OWLEntity> sig, Set<Set<OWLEntity>> encounteredSigs) {
        for (Set<OWLEntity> s : encounteredSigs) {
            if (s.equals(sig)) {
                return true;
            }
        }
        return false;
    }


    public Set<Set<OWLEntity>> generateGenuineSignature(OWLOntology ontology) {
        Set<Set<OWLEntity>> signatures = null;
        Set<OWLAxiom> axioms = ontology.getAxioms();

        // Cluster axioms so that each cluster has at least 2 relevant entities in the signature
        Set<Set<OWLEntity>> axiomGroups = new HashSet<>();
        Set<OWLEntity> currCluster = new HashSet<>();
        for (OWLAxiom ax : ontology.getAxioms()) {
            if (currCluster.size() > 1) {
                axiomGroups.add(currCluster);
                currCluster = new HashSet<>();
            }
            currCluster.addAll(getRelevantEntitiesInSignature(ax.getSignature()));
        }

        if (axiomGroups.size() > nIterations) {
            Set<Set<OWLEntity>> selectedSigs = new HashSet<>();
            ArrayList<Set<OWLEntity>> sigIndexing = new ArrayList<>(axiomGroups);
            Random r = new Random();
            int counter = 0;
            while (counter < nIterations){
                int i = r.nextInt(sigIndexing.size());
                Set<OWLEntity> sig = sigIndexing.get(i);
                if (sig != null){
                    selectedSigs.add(sig);
                    sigIndexing.set(i, null);
                    counter++;
                }
            }
            signatures = selectedSigs;
        } else {
            signatures = axiomGroups;
        }

        if(Generals.debug()) {
            for (Set<OWLEntity> sig: signatures) {
                System.err.println("Selected signature: ");
                for (OWLEntity e : sig) {
                    if (e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                    if (e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                    if (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing()))
                        System.err.println("Class:" + e.getIRI());
                }
            }
        }

        return signatures;
    }

    public Set<Set<OWLEntity>> generateRandomSignature(OWLOntology ontology) {
        Set<Set<OWLEntity>> signatures = new HashSet<>();

        while (signatures.size() < nIterations) {
            int bound01=computeBound(ontology, 0.001);
            int bound10=computeBound(ontology, 0.1);
            Set<OWLEntity> signature = selectRandomSignature(ontology, bound01);//1000);
            if (signature.size() < 10)  signature = selectRandomSignature(ontology, bound10);
            if (signature.size() < 4) continue;
            if (alreadyEncountered(signature, signatures)) continue;
            signatures.add(signature);
        }
        return signatures;
    }
}
