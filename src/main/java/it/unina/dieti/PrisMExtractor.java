package it.unina.dieti;

import java.util.Set;
import java.util.HashSet;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;


public class PrisMExtractor implements Extractor {
    private InseparabilityRelation relation;
    private int nThreads;
    public PrisMExtractor(InseparabilityRelation relation, int nThreads) {
        this.relation = relation;
        this.nThreads = nThreads;
    }
    public Set<OWLAxiom> runExtractor(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) {
        Set<OWLEntity> signatureWithoutIndividuals = new HashSet<>();
        for (OWLEntity e : signature) {
            if (!(e instanceof OWLNamedIndividual)) {
                signatureWithoutIndividuals.add(e);
            }
        }
        PrisM prisMextractor = new PrisM(ontology, relation, nThreads);
        Set<OWLAxiom> res = prisMextractor.extract(signatureWithoutIndividuals);
        prisMextractor.finishDisposal();
        return res;
    }

    public String name() {
        String res = "";
        switch (relation) {
        case MODEL_INSEPARABILITY:
            res = "PrisM-Model-Insep";
            break;
        case QUERY_INSEPARABILITY:
            res = "PrisM-Query-Insep";
            break;
        case WEAK_QUERY_INSEPARABILITY:
            res = "PrisM-Weak-Query-Insep";
            break;
        case FACT_INSEPARABILITY:
            res = "PrisM-Fact-Insep";
            break;
        case IMPLICATION_INSEPARABILITY:
            res = "PrisM-Implication-Insep";
            break;
        case CLASSIFICATION_INSEPARABILITY:
            res = "PrisM-Classification-Insep";
            break;
        }
        return res;
    }
}

