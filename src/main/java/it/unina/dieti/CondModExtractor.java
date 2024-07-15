package it.unina.dieti;

import java.util.Set;
import java.util.HashSet;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import it.unina.dieti.Extractor;
import it.unina.dieti.ABoxPreprocessor;

public class CondModExtractor implements Extractor {
    private Extractor tboxExtractor;
    public CondModExtractor(Extractor tboxExtractor) {
        this.tboxExtractor = tboxExtractor;
    }
    public Set<OWLAxiom> runExtractor(OWLOntologyManager manager, OWLOntology ontology, Set<OWLEntity> signature) throws OWLOntologyCreationException {
        Set<OWLAxiom> ABoxModule = ABoxPreprocessor.preprocessABox(ontology, signature);

        // Add ABoxModule's signature to signature
        Set<OWLEntity> modifiedSignature = new HashSet<>(signature);
        for (OWLAxiom ax : ABoxModule) {
            for (OWLEntity e : ax.getSignature()) {
                if (!(e instanceof OWLNamedIndividual)) {
                    if(modifiedSignature.add(e) && Generals.debug()) {
                        System.err.println("Added entity `" + e.toString() + "` to signature");
                    }
                }
            }
        }

        if (Generals.debug()) {
            System.err.println("SIGNATURE SIZE BEFORE PREPROC: " + signature.size());
            System.err.println("SIGNATURE SIZE AFTER PREPROC: " + modifiedSignature.size());
        }

        Set<OWLAxiom> intensionalPart = ontology.getTBoxAxioms(true);
        intensionalPart.addAll(ontology.getRBoxAxioms(true));

        String ontologyIRI = manager.getOntologyDocumentIRI(ontology).toString().replace("<","").replace(">", "");
        IRI newIRI = IRI.create(ontologyIRI + "_filtered_intensional");
        if (Generals.debug()) {
            System.err.println("Old ontology name: " + ontologyIRI);
            System.err.println("New ontology name: " + newIRI.toString());
        }

        OWLOntology o = manager.createOntology(intensionalPart, newIRI);

        Set<OWLAxiom> result = tboxExtractor.runExtractor(manager, o, modifiedSignature);
        result.addAll(ABoxModule);
        manager.removeOntology(o);
        return result;
    }

    public String name() {
        return "c-Mod + " + tboxExtractor.name();
    }
}

