package it.unina.dieti;

import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import it.unina.dieti.SyntacticLocalityModuleExtractor;
import java.util.Set;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import it.unina.dieti.Extractor;

public class CModExtractor implements Extractor {
    public Set<OWLAxiom> runExtractor(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) {
        SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, ontology, ModuleType.STAR, 1);
        return localityExtractor.extract(signature);
    }

    public String name() {
        return "CSTAR";
    }
}
