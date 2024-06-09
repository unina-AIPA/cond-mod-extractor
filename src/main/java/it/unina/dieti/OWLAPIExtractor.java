package it.unina.dieti;

import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import java.util.Set;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import it.unina.dieti.Extractor;

public class OWLAPIExtractor implements Extractor {
    ModuleType localityType;
    public OWLAPIExtractor(ModuleType localityType) {
        this.localityType = localityType;
    }
    public Set<OWLAxiom> runExtractor(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) {
        SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, ontology, localityType);
        return localityExtractor.extract(signature);
    }

    public String name() {
        switch (localityType) {
        case TOP:
            return "TOP";
        case BOT:
            return "BOT";
        case STAR:
            return "STAR";
        }
        return "";
    }
}
