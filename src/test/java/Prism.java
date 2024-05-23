import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import uk.ac.manchester.cs.owl.owlapi.OWLDataFactoryImpl;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import it.unina.dieti.SyntacticLocalityModuleExtractor;

import java.io.*;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.*;

public class Prism {

    static OWLOntology root_ontology;
    static OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
    static String signatureFile;


    private static SignatureReader reader = null;
    private static Prism inst = new Prism();


    public static void main(String[] args) throws IOException, OWLOntologyCreationException {

        if (args.length == 0) System.exit(0);


        signatureFile = args[0];
        reader = inst.new SignatureReader(signatureFile);


        long t = System.currentTimeMillis();
        inst.run();
        t = System.currentTimeMillis() - t;
        System.out.println(t + " ms");


        System.exit(0);
    }


    /* size */
    static long BOT_OWLAPI_S, STAR_OWLAPI_S;

    /* time */
    static long BOT_OWLAPI_T, STAR_OWLAPI_T;

    public void run() throws FileNotFoundException, OWLOntologyCreationException {


        System.out.println("signatureSize \t "
                + "BottomOWLAPI \t \t "
                + "StarOWLAPI");
        System.out.println("signatureSize \t "
                + "size \t time \t "
                + "size \t time");


        //and then we run the thing on the signatures that we have selected
        while (reader.hasNext()){

            BOT_OWLAPI_S = 0;  STAR_OWLAPI_S = 0;
            BOT_OWLAPI_T = 0;  STAR_OWLAPI_T = 0;

            loadOntology();

            System.out.println("# " + root_ontology.getLogicalAxiomCount() + "normalised axioms");
            int sigSize = getClassesAndObjectsInSignature(root_ontology.getSignature()).size();
            System.out.println("# " + sigSize + "predicates in normalised ontology");


            for (int i = 0; i < 400 ; i++) {
                System.out.println("# run number " + i);
                extractModulesForSignature(reader.next());
            }


            System.out.println( "Average:\t" + BOT_OWLAPI_S + "\t" + BOT_OWLAPI_T + "\t "
                    + STAR_OWLAPI_S + "\t" + STAR_OWLAPI_T + "\t ");


            unloadOntology();

            reader.hasNextOntology();

            reader.setFirst(true);
        }
        //System.exit(0);
    }

    protected Set<OWLEntity> getClassesAndObjectsInSignature(Set<OWLEntity> sig) {
        Set<OWLEntity> filteredSig = new HashSet<OWLEntity>();
        for (OWLEntity e : sig)
            if (e instanceof OWLObjectProperty ||
                    (e instanceof OWLClass && !(((OWLClass) e).isOWLThing() || ((OWLClass) e).isOWLNothing())))
                filteredSig.add(e);
        return filteredSig;
    }


    protected Set<OWLAxiom> logicalAxioms(Set<OWLAxiom> axioms) {
        Set<OWLAxiom> logicalAxioms = new HashSet<>();
        for (OWLAxiom axiom: axioms) {
            if (axiom.isOfType(AxiomType.TBoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.ABoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.RBoxAxiomTypes)) {
                logicalAxioms.add(axiom);
            }
        }

        return logicalAxioms;
    }


    public void extractModulesForSignature(Set<OWLEntity> signature) throws FileNotFoundException, OWLOntologyCreationException{


        System.out.println("# " + signature.toString());

        String s = signature.size() + " \t ";

        SyntacticLocalityModuleExtractor extractor;
        Long t = System.currentTimeMillis();

        long tmp, size;


        System.out.println("# BOT_OWLAPI");
        SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.BOT);
        Set<OWLAxiom> module = logicalAxioms(localityExtractor.extract(signature));
        size = module.size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        BOT_OWLAPI_S += size;
        BOT_OWLAPI_T += tmp;


        reloadOntology();
        t = System.currentTimeMillis();
        System.out.println("# STAR_OWLAPI");
        localityExtractor = new SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.STAR);
        Set<OWLAxiom> moduleTB = logicalAxioms(localityExtractor.extract(signature));
        size = moduleTB.size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        STAR_OWLAPI_S += size;
        STAR_OWLAPI_T += tmp;

        System.out.println(s);
    }


    private static void loadOntology(){
        try {
            root_ontology = manager.loadOntology(IRI.create(reader.getNextOntology()));

            System.out.println("\nLoaded ontology: " + reader.getNextOntology());

        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
            System.exit(0);
        }

    }

    private static void reloadOntology(){
        manager.removeOntology(root_ontology);
        manager = OWLManager.createOWLOntologyManager();
        try {
            root_ontology = manager.loadOntology(IRI.create(reader.getNextOntology()));
        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
        }
    }


    private static void unloadOntology(){
        manager.removeOntology(root_ontology);
        System.out.println("Unloaded");
    }

    public class SignatureReader implements Iterator<Set<OWLEntity>> {
        boolean first = true;

        File signatureFile;
        int counter = -1;
        Set<OWLEntity> nextSignature;
        OWLDataFactory factory = new OWLDataFactoryImpl();

        FileReader reader;
        BufferedReader br;

        final String clazz = "Class:";
        final String property = "Property:";

        String nextOntology;

        public SignatureReader(String s) throws FileNotFoundException, IOException {
            signatureFile = new File(s);

            reader = new FileReader(signatureFile);
            br = new BufferedReader(reader);

            nextOntology = readOntologyName(br.readLine());

        }


        private void setFirst(boolean first){
            this.first = first;
        }

        private String getNextOntology() {
            return nextOntology;
        }

        @Override
        public boolean hasNext() {
            return (nextOntology != null);
        }

        @Override
        public Set<OWLEntity> next() {
            if (nextOntology == null)
                return null;

            Set<OWLEntity> ret = null;
            try {
                ret = readSignature();
            } catch (IOException e) {
                e.printStackTrace();
            }

            return ret;
        }

        private Set<OWLEntity> readSignature() throws IOException{
            Set<OWLEntity> ret = new HashSet<OWLEntity>();

            String s = br.readLine();
            //System.out.println("readSignature READ: " + s);
            while (s != null){
                if (s.startsWith("# run") || s.startsWith("Average:")) {
                    if (first) first = false;
                    else break;
                }
                OWLEntity e = readEntitiesFromString(s);
                if (e != null) ret.add(e);
                s = br.readLine();
                //System.out.println("readSignature READ: " + s);
            }

            return ret;
        }

        private OWLEntity readEntitiesFromString(String s){
            OWLEntity e = null;

            if (s.startsWith(clazz)) {
                s = s.substring(clazz.length());
                e = factory.getOWLClass(IRI.create(s));
            }

            if (s.startsWith(property)){
                s = s.substring(property.length());
                e = factory.getOWLObjectProperty(IRI.create(s));
            }

            return e;
        }

        private boolean hasNextOntology() {

            String s = null;

            try {
                s = br.readLine(); //Unloaded
                //System.out.println("hasNextOntology READ: " + s);
                s = br.readLine(); //empty line
                //System.out.println("hasNextOntology READ: " + s);
                s = br.readLine(); //eof?
                //System.out.println("hasNextOntology READ: " + s);
            } catch (IOException e) {
                e.printStackTrace();
            }

            if (s == null) {
                nextOntology = null;

                try {
                    br.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }

                return false;
            } else {
                try {
                    s = br.readLine(); //Unloaded
                    //System.out.println("hasNextOntology READ: " + s);
                    s = br.readLine(); //empty line
                    //System.out.println("hasNextOntology READ: " + s);
                } catch (IOException e) {
                    e.printStackTrace();
                }

                nextOntology = readOntologyName(s);
                return true;
            }
        }

        private String readOntologyName(String s) {
            //System.out.println("readOntologyName: " + s);
            return  s.substring("Ontology:".length()).trim();
        }

        @Override
        public void remove() {}

    }

}



//                  "file:/Users/Iliana/Desktop/modules/abox/00001_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00024_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00347_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00354_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00350_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00351_normalised4PrisM.owl",
//                  "file:/Users/Iliana/Desktop/modules/abox/00463_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00471_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00477_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00545_normalised4PrisM.owl",
//					"file:/Users/Iliana/Desktop/modules/abox/00775_normalised4PrisM.owl"


