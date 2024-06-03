package it.unina.dieti;

import java.util.Set;
import java.util.HashSet;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;

// Algorithm of Definition 6
public class ABoxPreprocessor {
    public static Set<OWLAxiom> preprocessABox(OWLOntology ontology, Set<OWLEntity> signature) {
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
        if (Generals.debug()) {
            System.err.println("ABOX SIZE AFTER PREPROCESSING: " + ABoxModule.size());
        }
        return ABoxModule;
    }
}
