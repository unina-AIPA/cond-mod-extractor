package it.unina.dieti;

import java.util.Set;
import org.semanticweb.owlapi.model.*;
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

    public String getOntologyPath() {
        return ontologyPath;
    }

    public Set<Set<OWLEntity>> getSignatures() {
        return signatures;
    }

    public boolean withPrism() {
        return withPrism;
    }
}
