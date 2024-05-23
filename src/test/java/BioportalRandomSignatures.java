import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;

import java.io.FileNotFoundException;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class BioportalRandomSignatures extends BioportalGenuineSignatures {

    public static void main(String[] args){

        if (args.length == 0) System.exit(0);
        
        folder = args[0];
        
        args = new String[]{

                    folder + "/1-insecth.insecth.3.owl.xml"//,
        //            folder + "/2-admin.nurse-administrator.1.owl.xml"//,
        //            folder + "/3-surgical.nurse-surgical.1.owl.xml",
        //            folder + "/4-trans.nurse-transitional.1.owl.xml",
        //            folder + "/5-nmosp.neuromorphoorg-species-ontology.15.owl.xml",
        //            folder + "/6-nemo.neural-electromagnetic-ontology.24.owl.xml",
        //            folder + "/7-mwla.medical-web-lifestyle-aggregator.1.owl.xml",
        //            folder + "/8-ccon.cerrado-concepts-and-plant-community-dynamics.8.owl.xml",
        //            folder + "/9-bof.biodiversity-ontology.2.owl.xml",
        //            folder + "/10-nmobr.neuromorphoorg-brain-region-ontologies.30.owl.xml",
        //            folder + "/11-hao.hymenoptera-anatomy-ontology.24.owl.xml",
        //            folder + "/12-ontoad.bilingual-ontology-of-alzheimers-disease-and-related-diseases.2.owl.xml",
        //            folder + "/13-mono.monogenean-ontology.2.owl.xml",
        //            folder + "/14-pdo_cas.plant-diversity-ontology.1.owl.xml",
        //            folder + "/15-cu-vo.venom-ontology.1.owl.xml",
        //            folder + "/16-ncit.national-cancer-institute-thesaurus.47.owl.xml",
        //            folder + "/17-biomodels.biomodels-ontology.3.owl.xml"
        };

        

        for(int i = 0; i < args.length; i++) {
            System.out.println("\n\n\nOntology: " + args[i] + "\n\n\n");
            iri_onto = args[i];

/*
            try {

                root_ontology = manager.loadOntology(IRI.create(iri_onto));
                System.out.println("\n\n\nOntology: " + iri_onto);
                System.out.println("\nLogicalAxioms: " + root_ontology.getLogicalAxiomCount());
                System.out.println("\nTBoxAxioms: " + root_ontology.getTBoxAxioms(true).size());
                System.out.println("\nABoxAxioms: " + root_ontology.getABoxAxioms(true).size());
                System.out.println("\nRBoxAxioms: " + root_ontology.getRBoxAxioms(true).size());
                System.out.println("\nClasses: " + root_ontology.getClassesInSignature().size());
                System.out.println("\nObjectProperties: " + root_ontology.getObjectPropertiesInSignature().size());
                System.out.println("\nDataProperties: " + root_ontology.getDataPropertiesInSignature().size());
                System.out.println("\nIndividuals: " + root_ontology.getIndividualsInSignature().size());



            } catch (OWLOntologyCreationException e) {
                e.printStackTrace();
                System.exit(0);
            }

*/
            loadOntology();

            try {
                new BioportalRandomSignatures().run();
            } catch (FileNotFoundException | OWLOntologyCreationException e) {
                e.printStackTrace();
            }

        }

        System.exit(0);


    }


    @Override
    public void run() throws FileNotFoundException, OWLOntologyCreationException{

        BOT_OWLAPI_S = 0; STAR_OWLAPI_S = 0; COND_BOT_OWLAPI_S = 0; COND_STAR_OWLAPI_S = 0;
        BOT_OWLAPI_T = 0; STAR_OWLAPI_T = 0; COND_BOT_OWLAPI_T = 0; COND_STAR_OWLAPI_T = 0;

        botOWLApiSize.clear();
        botOWLApiTmp.clear();
        starOWLApiSize.clear();
        starOWLApiTmp.clear();
        condBotOWLApiSize.clear();
        condBotOWLApiTmp.clear();
        condStarOWLApiSize.clear();
        condStarOWLApiTmp.clear();
        signatureSize.clear();
        numberOfClassesInSignature.clear();
        numberOfPropertiesInSignature.clear();
        numberOfPropertiesInSignature.clear();

        System.err.println("# " + axioms.size() + "normalised axioms");
        int sigSize = getClassesAndObjectsInSignature(root_ontology.getSignature()).size();
        System.err.println("# " + sigSize + "predicates in normalised ontology");

//        System.out.println("signatureSize \t "
//                + "BottomOWLAPI \t \t "
//                + "StarOWLAPI \t \t "
//                + "CBottomOWLAPI \t \t "
//                + "CStarOWLAPI");
//        System.out.println("signatureSize \t "
//                + "size \t time \t "
//                + "size \t time \t "
//                + "size \t time \t "
//                + "size \t time");


        Set<Set<OWLEntity>>  signatures = new HashSet<>();
        //Set<OWLEntity>  sig = new HashSet<>();

        //OWLDataFactory df = OWLManager.createOWLOntologyManager().getOWLDataFactory();


       
        while (signatures.size() < nIterations){
            Set<OWLEntity> signature = selectRandomSignature(root_ontology, 500);//1000);
            if (signature.size() < 10)  signature = selectRandomSignature(root_ontology, 100);
            if (signature.size() < 4) continue;
            if (alreadyEncountered(signature, signatures)) continue;
            signatures.add(signature);
            System.out.println(signatures.size());
        }
        

        //and then we run the thing on the signatures that we have selected
        int counter = 0;
        for (Set<OWLEntity>  signature: signatures){
            System.err.println("# run number "+ counter++);
            for (OWLEntity e: signature) {
                if(e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                if(e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.err.println("Class:" + e.getIRI());
            }
            try {
                extractModulesForSignature(signature);
            } catch (Exception e) {
                reloadOntology();
                counter--;
                System.err.println("\nCATCHED EXCEPTION\n");
            }
        }



        printStatistics();
        unloadOntology();
        //System.exit(0);
    }



    protected Set<OWLEntity> selectRandomSignature(OWLOntology o, int bound){
        Set<OWLEntity> selected = new HashSet<OWLEntity>();

        Random r = new Random();
        for (OWLEntity e : getClassesInstancesAndObjectsInSignature(
                o.getSignature()))
            if (r.nextInt(bound) < 1){//0.1% of the signature
                selected.add(e);
//				break;
            }

        //System.out.println("# signature of size " + selected.size());
        //System.out.println("# " + selected.toString());
        return selected;
    }

}






