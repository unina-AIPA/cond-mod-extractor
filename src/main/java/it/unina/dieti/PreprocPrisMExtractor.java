package it.unina.dieti;

import java.util.Set;
import java.util.HashSet;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;
import it.unina.dieti.ABoxPreprocessor;
import it.unina.dieti.Extractor;
import it.unina.dieti.PrisMExtractor;


public class PreprocPrisMExtractor implements Extractor {
    private Extractor prisM;

    public PreprocPrisMExtractor(InseparabilityRelation relation, int nThreads) {
        this.prisM = new PrisMExtractor(relation, nThreads);
    }

    private OWLOntology preprocessOntology(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) throws OWLOntologyCreationException {
        Set<OWLAxiom> preprocOntologyAxioms = ontology.getTBoxAxioms(true);
        preprocOntologyAxioms.addAll(ontology.getRBoxAxioms(true));
        preprocOntologyAxioms.addAll(ABoxPreprocessor.preprocessABox(ontology, signature));
        String ontologyIRI = manager.getOntologyDocumentIRI(ontology).toString().replace("<","").replace(">", "");
        return manager.createOntology(preprocOntologyAxioms, IRI.create(ontologyIRI.replace(".owl", "_filtered.owl")));
    }

    public Set<OWLAxiom> runExtractor(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) throws OWLOntologyCreationException {
        OWLOntology preprocOntology = preprocessOntology(manager, ontology, signature);
        Set<OWLAxiom> res = prisM.runExtractor(manager, preprocOntology, signature);
        manager.removeOntology(preprocOntology);
        return res;
    }

    public String name() {
        return prisM.name() + " With Preprocessing";
    }
}


