package it.unina.dieti;

import org.semanticweb.owlapi.model.*;
import java.util.Set;

public interface Extractor {
    /* Run module extractor and return the resulting module */
    public Set<OWLAxiom> runExtractor(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) throws OWLOntologyCreationException;
    /* Get extractor name */
    public String name();
}
