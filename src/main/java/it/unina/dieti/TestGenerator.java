package it.unina.dieti;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;

import java.util.Set;
import java.util.ArrayList;
import java.io.InputStream;

// Generate test cases to execute
public class TestGenerator {
    OWLOntologyManager manager;
    int nIterations;

    public TestGenerator(OWLOntologyManager manager, int nIterations) {
        this.manager = manager;
        this.nIterations = nIterations;
    }

    public void generate(String bioportalGenuineTestOutput, String bioportalRandomTestOutput, String dolceGenuineTestOutput, String dolceRandomTestOutput) {
        SignatureGenerator g = new SignatureGenerator(nIterations);

        String bioportalFolder = "/testOntologies_BioPortal/";
        String[] bioportalOntologies = new String[]{
            "1-insecth.insecth.3.owl.xml",
            "2-admin.nurse-administrator.1.owl.xml",
            "3-surgical.nurse-surgical.1.owl.xml",
            "4-trans.nurse-transitional.1.owl.xml",
            "5-nmosp.neuromorphoorg-species-ontology.15.owl.xml",
            "6-nemo.neural-electromagnetic-ontology.24.owl.xml",
            "7-mwla.medical-web-lifestyle-aggregator.1.owl.xml",
            "8-ccon.cerrado-concepts-and-plant-community-dynamics.8.owl.xml",
            "9-bof.biodiversity-ontology.2.owl.xml",
            "10-nmobr.neuromorphoorg-brain-region-ontologies.30.owl.xml",
            "11-hao.hymenoptera-anatomy-ontology.24.owl.xml",
            "12-ontoad.bilingual-ontology-of-alzheimers-disease-and-related-diseases.2.owl.xml",
            "13-mono.monogenean-ontology.2.owl.xml",
            "14-pdo_cas.plant-diversity-ontology.1.owl.xml",
            "15-cu-vo.venom-ontology.1.owl.xml",
            "16-ncit.national-cancer-institute-thesaurus.47.owl.xml",
            "17-biomodels.biomodels-ontology.3-no-blanks.owl.xml"
        };
        generateTests(g, bioportalFolder, bioportalOntologies, bioportalGenuineTestOutput, bioportalRandomTestOutput, false);

        String dolceFolder = "/testOntologies_PrisM_jair2015/";
        String[] dolceOntologies = new String[] {
            "00001_normalised4PrisM.owl",
            "00024_normalised4PrisM.owl",
            "00347_normalised4PrisM.owl", // fallisce-random
            "00350_normalised4PrisM.owl",
            "00351_normalised4PrisM.owl",
            "00354_normalised4PrisM.owl",
            "00463_normalised4PrisM-no-blanks.owl",
            //"00471_normalised4PrisM.owl",
            //"00477_normalised4PrisM.owl", // fallisce-genuine; fallisce-random
            //"00545_normalised4PrisM.owl",
            "00775_normalised4PrisM.owl"
        };
        generateTests(g, dolceFolder, dolceOntologies, dolceGenuineTestOutput, dolceRandomTestOutput,true);
    }

    private void generateTests(SignatureGenerator g, String folder, String[] ontologies, String genuineTestOutput, String randomTestOutput, boolean withPrism) {
        try {
            ArrayList<TestCase> genuineTests = new ArrayList<TestCase>();
            ArrayList<TestCase> randomTests = new ArrayList<TestCase>();
            for (String ontology: ontologies) {
                if (Generals.debug()) {
                    System.err.println("Generating signature for ontology: " + folder + ontology);
                }
                InputStream ontologyDocument = getClass().getResourceAsStream(folder + ontology);
                OWLOntology ont = manager.loadOntologyFromOntologyDocument(ontologyDocument);
                Set<Set<OWLEntity>> genuineSignatures = g.generateGenuineSignature(ont);
                Set<Set<OWLEntity>> randomSignatures = g.generateRandomSignature(ont);
                genuineTests.add(new TestCase(folder + ontology, genuineSignatures, withPrism));
                randomTests.add(new TestCase(folder + ontology, randomSignatures, withPrism));
                manager.removeOntology(ont);
                ontologyDocument.close();
            }
            it.unina.dieti.TestCaseSerialization.writeTestSuite(genuineTestOutput, genuineTests);
            it.unina.dieti.TestCaseSerialization.writeTestSuite(randomTestOutput, randomTests);
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }
}
