import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.model.parameters.Imports;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.*;


public class BioportalGenuineSignatures {

    private static final boolean INCLUDED=true;
    static OWLOntology root_ontology;
    static String root_ontology_iri;
    static OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
    static String iri_onto;
    static Set<OWLAxiom> axioms;
    //	static String outputFileName = "RandomSignaturesTestResults.txt";

    protected static boolean timeout = false;
    static long timeoutSecs = 32400;//9h
    TimerTask task = new TimerTask(){
        public void run(){
            if( timeout ){
                System.out.println( "TIMEOUT!!" );
                System.exit( 0 );
            }
        }
    };

    static int nIterations = 400;
    static int nThreads = 16;

    static String folder;




    public static void main(String[] args) throws FileNotFoundException {

        if (args.length == 0) System.exit(0);

        folder = args[0];



        System.out.println("folder: "+folder);


            args = new String[]{

                    folder + "/1-insecth.insecth.3.owl.xml",
                    folder + "/2-admin.nurse-administrator.1.owl.xml"//,
                    //  folder + "/3-surgical.nurse-surgical.1.owl.xml",
                    //  folder + "/4-trans.nurse-transitional.1.owl.xml",
                    //  folder + "/5-nmosp.neuromorphoorg-species-ontology.15.owl.xml",
                    //  folder + "/6-nemo.neural-electromagnetic-ontology.24.owl.xml",
                    //  folder + "/7-mwla.medical-web-lifestyle-aggregator.1.owl.xml",
                    //  folder + "/8-ccon.cerrado-concepts-and-plant-community-dynamics.8.owl.xml",
                    //  folder + "/9-bof.biodiversity-ontology.2.owl.xml",
                    //  folder + "/10-nmobr.neuromorphoorg-brain-region-ontologies.30.owl.xml",
                    //  folder + "/11-hao.hymenoptera-anatomy-ontology.24.owl.xml",
                    //  folder + "/12-ontoad.bilingual-ontology-of-alzheimers-disease-and-related-diseases.2.owl.xml",
                    //  folder + "/13-mono.monogenean-ontology.2.owl.xml",
                    //  folder + "/14-pdo_cas.plant-diversity-ontology.1.owl.xml",
                    //  folder + "/15-cu-vo.venom-ontology.1.owl.xml",
                    //  folder + "/16-ncit.national-cancer-institute-thesaurus.47.owl.xml",
                    //  folder + "/17-biomodels.biomodels-ontology.3.owl.xml"

            };
        PrintStream console = System.out;
        File file = new File("BioportalGenuineSignatureOutput.txt");
        FileOutputStream fos;
        try {
            fos = new FileOutputStream(file);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
        PrintStream ps = new PrintStream(fos);
        System.setOut(ps);

        for(int i = 0; i < args.length; i++) {
            System.out.println("\n\n\nOntology: " + args[i] + "\n\n\n" );
            System.err.println("\n\n\nOntology: " + args[i] + "\n\n\n" );
            iri_onto = args[i];
            loadOntology();

            try {
                new BioportalGenuineSignatures().run();
            } catch (FileNotFoundException | OWLOntologyCreationException e) {
                e.printStackTrace();
            }

        }

        System.setOut(console);

        System.exit(0);
    }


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

//        System.err.println("signatureSize \t "
//                + "BottomOWLAPI \t \t "
//                + "StarOWLAPI \t \t "
//                + "CBottomOWLAPI \t \t "
//                + "CStarOWLAPI");
//        System.err.println("signatureSize \t "
//                + "size \t time \t "
//                + "size \t time \t "
//                + "size \t time \t "
//                + "size \t time");

        Set<OWLAxiom> axioms = selectAxioms();
//        Set<OWLAxiom> axioms = new HashSet<OWLAxiom>();
//        for (OWLAxiom ax : BioportalGenuineSignatures.axioms)
//            if (getClassesAndObjectsInSignature(ax.getSignature()).size() > 1)
//                axioms.add(ax);
//        if (axioms.size() > nIterations){
//            OWLAxiom[] axiomsIndexing = indexAxioms(axioms);
//            axioms.clear();
//            Random r = new Random();
//            int counter = 0;
//            while (counter < nIterations){
//                int i = r.nextInt(axiomsIndexing.length);
//                OWLAxiom ax = axiomsIndexing[i];
//                if (ax != null){
//                    if (getClassesAndObjectsInSignature(ax.getSignature()).size() < 2){
//                        axiomsIndexing[i] = null;
//                    }
//                    else{
//                        axioms.add(ax);
//                        axiomsIndexing[i] = null;
//                        counter++;
//                    }
//                }
//            }
//        }

        System.err.println("# " + axioms.size() + " axioms selected out of " + BioportalGenuineSignatures.axioms.size());

        //and then we run the thing on the axioms that we have selected
        int counter = 0;
        for (OWLAxiom ax : axioms){
            Set<OWLEntity> signature=getClassesInstancesAndObjectsInSignature(
                    ax.getSignature()) ;
            System.err.println("# run number "+ counter++);
            System.err.println("# axiom: " + ax.toString());
            for (OWLEntity e: signature) {
                if(e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                if(e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.err.println("Class:" + e.getIRI());
            }

            extractModulesForSignature(signature);
        }

        //System.err.println( "Average:\t" + BOT_OWLAPI_S + "\t" + BOT_OWLAPI_T + "\t "
        //        + STAR_OWLAPI_S + "\t" + STAR_OWLAPI_T + "\t "
        //        + COND_BOT_OWLAPI_S + "\t" + COND_BOT_OWLAPI_T + "\t "
        //        + COND_STAR_OWLAPI_S + "\t" + COND_STAR_OWLAPI_T);

        printStatistics();

        unloadOntology();
    }

    protected Set<OWLAxiom> selectAxioms(){
        Set<OWLAxiom> axioms = new HashSet<OWLAxiom>();
        for (OWLAxiom ax : BioportalGenuineSignatures.axioms)
            if (getClassesInstancesAndObjectsInSignature(ax.getSignature()).size() > 1)
                axioms.add(ax);
        if (axioms.size() > nIterations){
            OWLAxiom[] axiomsIndexing = indexAxioms(axioms);
            axioms.clear();
            Random r = new Random();
            int counter = 0;
            while (counter < nIterations){
                int i = r.nextInt(axiomsIndexing.length);
                OWLAxiom ax = axiomsIndexing[i];
                if (ax != null){
                    if (getClassesAndObjectsInSignature(ax.getSignature()).size() < 2){
                        axiomsIndexing[i] = null;
                    }
                    else{
                        axioms.add(ax);
                        axiomsIndexing[i] = null;
                        counter++;
                    }
                }
            }
        }
        return axioms;
    }

    protected void printStatistics() {
        long botSizeLength= (long) botOWLApiSize.size();
        long botTmpLength= (long) botOWLApiTmp.size();

        long starSizeLength= (long) botOWLApiSize.size();
        long starTmpLength= (long) botOWLApiTmp.size();

        long condBotSizeLength= (long) condBotOWLApiSize.size();
        long condBotTmpLength= (long) condBotOWLApiTmp.size();

        long condStarSizeLength= (long) condStarOWLApiSize.size();
        long condStarTmpLength= (long) condStarOWLApiTmp.size();

        double botSizeAverage, botTmpAverage, starSizeAverage, starTmpAverage,
                condBotSizeAverage, condBotTmpAverage, condStarSizeAverage, condStarTmpAverage;

        double botSizeSD, botTmpSD, starSizeSD, starTmpSD,
                condBotSizeSD, condBotTmpSD, condStarSizeSD, condStarTmpSD;

        long botSizeMedian, botTmpMedian, starSizeMedian, starTmpMedian,
                condBotSizeMedian, condBotTmpMedian, condStarSizeMedian, condStarTmpMedian;

        double signatureSizeAverage= ((double)signatureSize.stream().mapToInt(Integer::intValue).sum()/ signatureSize.size());

        int totNumClasses=numberOfClassesInSignature.stream().mapToInt(Integer::intValue).sum();
        int totNumProperties=numberOfPropertiesInSignature.stream().mapToInt(Integer::intValue).sum();
        int totNumNamedIndividuals=numberOfNamedIndividualsInSignature.stream().mapToInt(Integer::intValue).sum();

        double percOfClasses= ((double) totNumClasses/(totNumClasses+totNumProperties+totNumNamedIndividuals))*100;
        double percOfProp= ((double) totNumProperties/(totNumClasses+totNumProperties+totNumNamedIndividuals))*100;
        double percOfIndiv= ((double) totNumNamedIndividuals/(totNumClasses+totNumProperties+totNumNamedIndividuals))*100;


        //Sort Data
        Collections.sort(botOWLApiSize);
        Collections.sort(botOWLApiTmp);
        Collections.sort(starOWLApiSize);
        Collections.sort(starOWLApiTmp);
        Collections.sort(condBotOWLApiSize);
        Collections.sort(condBotOWLApiTmp);
        Collections.sort(condStarOWLApiSize);
        Collections.sort(condStarOWLApiTmp);


        //Compute average and SD for the variable Size

        long botSizeAcc=0;
        for(int i=0;i<botSizeLength ;i++)
            botSizeAcc+=botOWLApiSize.get(i);
        botSizeAverage=((double) botSizeAcc)/botSizeLength;

        double quadBotSizeAcc=0;
        for(int i=0;i<botSizeLength ;i++)
            quadBotSizeAcc+= Math.pow(botOWLApiSize.get(i)-botSizeAverage,2);
        botSizeSD=  Math.sqrt(quadBotSizeAcc/(botSizeLength-1));

        botSizeMedian=botOWLApiSize.get((int)botSizeLength/2);

        long starSizeAcc=0;
        for(int i=0;i<starSizeLength ;i++)
            starSizeAcc+=starOWLApiSize.get(i);
        starSizeAverage=((double) starSizeAcc)/starSizeLength;

        double quadStarSizeAcc=0;
        for(int i=0;i<starSizeLength ;i++)
            quadStarSizeAcc+= Math.pow(starOWLApiSize.get(i)-starSizeAverage,2);
        starSizeSD= Math.sqrt(quadStarSizeAcc/(starSizeLength-1));

        starSizeMedian=starOWLApiSize.get((int)starSizeLength/2);

        long condBotSizeAcc=0;
        for(int i=0;i<condBotSizeLength ;i++)
            condBotSizeAcc+=condBotOWLApiSize.get(i);
        condBotSizeAverage=((double) condBotSizeAcc)/condBotSizeLength;

        double quadCondBotSizeAcc=0;
        for(int i=0;i<condBotSizeLength ;i++)
            quadCondBotSizeAcc+= Math.pow(condBotOWLApiSize.get(i)-condBotSizeAverage,2);
        condBotSizeSD=  Math.sqrt(quadCondBotSizeAcc/(condBotSizeLength-1));

        condBotSizeMedian=condBotOWLApiSize.get((int)condBotSizeLength/2);

        long condStarSizeAcc=0;
        for(int i=0;i<condStarSizeLength ;i++)
            condStarSizeAcc+=condStarOWLApiSize.get(i);
        condStarSizeAverage=((double) condStarSizeAcc)/condStarSizeLength;

        double quadCondStarSizeAcc=0;
        for(int i=0;i<condStarSizeLength ;i++)
            quadCondStarSizeAcc+= Math.pow(condStarOWLApiSize.get(i)-condStarSizeAverage,2);
        condStarSizeSD=  Math.sqrt(quadCondStarSizeAcc/(condStarSizeLength-1));

        condStarSizeMedian=condStarOWLApiSize.get((int)condStarSizeLength/2);

        //Compute average and SD for the variable Tmp


        long botTmpAcc=0;
        for(int i=0;i<botTmpLength ;i++)
            botTmpAcc+=botOWLApiTmp.get(i);
        botTmpAverage=((double) botTmpAcc)/botTmpLength;

        double quadBotTmpAcc=0;
        for(int i=0;i<botTmpLength ;i++)
            quadBotTmpAcc+= Math.pow(botOWLApiTmp.get(i)-botTmpAverage,2);
        botTmpSD=  Math.sqrt(quadBotTmpAcc/(botTmpLength-1));


        botTmpMedian=botOWLApiTmp.get((int)botTmpLength/2);

        long starTmpAcc=0;
        for(int i=0;i<starTmpLength ;i++)
            starTmpAcc+=starOWLApiTmp.get(i);
        starTmpAverage=((double) starTmpAcc)/starTmpLength;

        double quadStarTmpAcc=0;
        for(int i=0;i<starTmpLength ;i++)
            quadStarTmpAcc+= Math.pow(starOWLApiTmp.get(i)-starTmpAverage,2);
        starTmpSD=  Math.sqrt(quadStarTmpAcc/(starTmpLength-1));

        starTmpMedian=starOWLApiTmp.get((int)starTmpLength/2);

        long condBotTmpAcc=0;
        for(int i=0;i<condBotTmpLength ;i++)
            condBotTmpAcc+=condBotOWLApiTmp.get(i);
        condBotTmpAverage=((double) condBotTmpAcc)/condBotTmpLength;

        double quadCondBotTmpAcc=0;
        for(int i=0;i<condBotTmpLength ;i++)
            quadCondBotTmpAcc+= Math.pow(condBotOWLApiTmp.get(i)-condBotTmpAverage,2);
        condBotTmpSD=  Math.sqrt(quadCondBotTmpAcc/(condBotTmpLength-1));

        condBotTmpMedian=condBotOWLApiTmp.get((int)condBotTmpLength/2);


        long condStarTmpAcc=0;
        for(int i=0;i<condStarTmpLength ;i++)
            condStarTmpAcc+=condStarOWLApiTmp.get(i);
        condStarTmpAverage=((double) condStarTmpAcc)/condStarTmpLength;

        double quadCondStarTmpAcc=0;
        for(int i=0;i<condStarTmpLength ;i++)
            quadCondStarTmpAcc+= Math.pow(condStarOWLApiTmp.get(i)-condStarTmpAverage,2);
        condStarTmpSD=  Math.sqrt(quadCondStarTmpAcc/(condStarTmpLength-1));


        condStarTmpMedian=condStarOWLApiTmp.get((int)condStarTmpLength/2);
        //print statistics

        System.out.println("\n"+"STATISTICS of "+root_ontology_iri+"\n");

        System.out.println("Lengths: "+botSizeLength+" "+botTmpLength+" "
                +starSizeLength+" "+starTmpLength+" "+condBotSizeLength+" "
                +condStarSizeLength+" "+condStarTmpLength);
        System.out.println("Average signature size: "+signatureSizeAverage+"\n");
        System.out.println("Percentage of Classes/Properties/Named Individuals: "+percOfClasses+" "+percOfProp+" "+percOfIndiv);

        System.out.println("Type: mean +/- SD median");

        System.out.println("BOT SIZE: "+botSizeAverage+"+/-"+botSizeSD+" "+botSizeMedian);
        System.out.println("STAR SIZE: "+starSizeAverage+"+/-"+starSizeSD+" "+starSizeMedian);
        System.out.println("CBOT SIZE: "+condBotSizeAverage+"+/-"+condBotSizeSD+" "+condBotSizeMedian);
        System.out.println("CSTAR SIZE: "+condStarSizeAverage+"+/-"+condStarSizeSD+" "+condStarSizeMedian);
        System.out.println("\n");
        System.out.println("BOT TMP: "+botTmpAverage+"+/-"+botTmpSD+" "+botTmpMedian);
        System.out.println("STAR TMP: "+starTmpAverage+"+/-"+starTmpSD+" "+starTmpMedian);
        System.out.println("CBOT TMP: "+condBotTmpAverage+"+/-"+condBotTmpSD+" "+condBotTmpMedian);
        System.out.println("CSTAR TMP: "+condStarTmpAverage+"+/-"+condStarTmpSD+" "+condStarTmpMedian);
        System.out.println("\n");
    }

    protected OWLAxiom[] indexAxioms(Set<OWLAxiom> axioms){
        OWLAxiom[] ret = new OWLAxiom[axioms.size()];
        int counter = 0;
        for (OWLAxiom ax : axioms)
            if (getClassesAndObjectsInSignature(ax.getSignature()).size()>1)
                ret[counter++] = ax;
        return ret;
    }

    protected Set<OWLEntity> getClassesAndObjectsInSignature(Set<OWLEntity> sig) {
        Set<OWLEntity> filteredSig = new HashSet<OWLEntity>();
        for (OWLEntity e : sig)
            if (e instanceof OWLObjectProperty ||
                    (e instanceof OWLClass && !(((OWLClass) e).isOWLThing() || ((OWLClass) e).isOWLNothing())))
                filteredSig.add(e);
        return filteredSig;
    }


    protected Set<OWLEntity> getClassesInstancesAndObjectsInSignature(Set<OWLEntity> sig) {
        Set<OWLEntity> filteredSig = new HashSet<OWLEntity>();
        for (OWLEntity e : sig)
            if (e instanceof OWLObjectProperty || e instanceof OWLNamedIndividual ||
                    (e instanceof OWLClass && !(((OWLClass) e).isOWLThing() || ((OWLClass) e).isOWLNothing())))
                filteredSig.add(e);
        return filteredSig;
    }
    protected boolean alreadyEncountered(Set<OWLEntity> sig, Set<Set<OWLEntity>> encounteredSignatures){
        for (Set<OWLEntity> encSig : encounteredSignatures)
            if (emptyDiff(sig, encSig))
                return true;
        return false;
    }

    protected boolean emptyDiff(Set<OWLEntity> set1, Set<OWLEntity> set2){
        Set<OWLEntity> auxSet1 = new HashSet<OWLEntity>(set1);
        Set<OWLEntity> auxSet2 = new HashSet<OWLEntity>(set2);
        auxSet1.removeAll(set2);
        auxSet2.removeAll(set1);
        return (auxSet1.isEmpty() && auxSet2.isEmpty());
    }

    protected static Set<OWLAxiom> logicalAxioms(Set<OWLAxiom> axioms) {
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


    static long BOT_OWLAPI_S, STAR_OWLAPI_S, COND_BOT_OWLAPI_S, COND_STAR_OWLAPI_S;

    static long BOT_OWLAPI_T, STAR_OWLAPI_T, COND_BOT_OWLAPI_T, COND_STAR_OWLAPI_T;


    static ArrayList<Integer> signatureSize=new ArrayList<Integer>();

    static ArrayList<Integer> numberOfClassesInSignature=new ArrayList<Integer>();
    static ArrayList<Integer> numberOfPropertiesInSignature=new ArrayList<Integer>();
    static ArrayList<Integer> numberOfNamedIndividualsInSignature=new ArrayList<Integer>();
    static ArrayList<Long> botOWLApiSize=new ArrayList<Long>();
    static ArrayList<Long> starOWLApiSize=new ArrayList<Long>();
    static ArrayList<Long> condBotOWLApiSize=new ArrayList<Long>();
    static ArrayList<Long> condStarOWLApiSize=new ArrayList<Long>();

    static ArrayList<Long> botOWLApiTmp=new ArrayList<Long>();
    static ArrayList<Long> starOWLApiTmp=new ArrayList<Long>();
    static ArrayList<Long> condBotOWLApiTmp=new ArrayList<Long>();
    static ArrayList<Long> condStarOWLApiTmp=new ArrayList<Long>();


    public void extractModulesForSignature(Set<OWLEntity> signature) throws FileNotFoundException, OWLOntologyCreationException{

        long tmp, size;
        int numC=0;
        int numP=0;
        int numI=0;

        System.err.println("# signature of size " + signature.size());
        System.err.println("# " + signature.toString());

        String s = signature.size() + " \t ";


        signatureSize.add(signature.size());

        for (OWLEntity e: signature) {
            if(e instanceof OWLNamedIndividual) numI++;
            if(e instanceof OWLObjectProperty) numP++;
            if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) numC++;
        }

        numberOfNamedIndividualsInSignature.add(numI);
        numberOfPropertiesInSignature.add(numP);
        numberOfClassesInSignature.add(numC);

        Long t = System.currentTimeMillis();

        //System.err.println("# BOT_OWLAPI");
        SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.BOT, 1);
        size =(long) logicalAxioms(localityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        BOT_OWLAPI_S += size;
        BOT_OWLAPI_T += tmp;
        botOWLApiSize.add(size);
        botOWLApiTmp.add(tmp);


        reloadOntology();
        t = System.currentTimeMillis();
        //System.err.println("# STAR_OWLAPI");
        localityExtractor = new SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.STAR, 1);
        size = (long) logicalAxioms(localityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        STAR_OWLAPI_S += size;
        STAR_OWLAPI_T += tmp;
        starOWLApiSize.add(size);
        starOWLApiTmp.add(tmp);


        reloadOntology();
        t = System.currentTimeMillis();
        //System.err.println("# COND_BOT_OWLAPI");
        it.unina.dieti.SyntacticLocalityModuleExtractor condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.BOT);
        size = (long) logicalAxioms(condLocalityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        COND_BOT_OWLAPI_S += size;
        COND_BOT_OWLAPI_T += tmp;
        condBotOWLApiSize.add(size);
        condBotOWLApiTmp.add(tmp);


        reloadOntology();
        t = System.currentTimeMillis();
        //System.err.println("# COND_STAR_OWLAPI");
        condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.STAR);
        size = (long) logicalAxioms(condLocalityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        COND_STAR_OWLAPI_S += size;
        COND_STAR_OWLAPI_T += tmp;
        condStarOWLApiSize.add(size);
        condStarOWLApiTmp.add(tmp);

        System.err.println(s);


     //   System.out.println(s);
    }



    static void loadOntology(){
        try {

            root_ontology = manager.loadOntology(IRI.create(iri_onto));

            root_ontology_iri = manager.getOntologyDocumentIRI(root_ontology).toString().replace("<","").replace(">", "");//getOWLOntologyManager().getOntologyDocumentIRI(root_ontology).toString();
            axioms = logicalAxioms(root_ontology.getAxioms());

            System.out.println("\nLoaded ontology: " + iri_onto);

            System.out.println("\nLogicalAxioms: " + root_ontology.getLogicalAxiomCount());
            System.out.println("\nTBoxAxioms: " + root_ontology.getTBoxAxioms(INCLUDED).size());
            System.out.println("\nABoxAxioms: " + root_ontology.getABoxAxioms(INCLUDED).size());
            System.out.println("\nRBoxAxioms: " + root_ontology.getRBoxAxioms(INCLUDED).size());
            System.out.println("\nClasses: " + root_ontology.getClassesInSignature().size());
            System.out.println("\nObjectProperties: " + root_ontology.getObjectPropertiesInSignature().size());
            System.out.println("\nDataProperties: " + root_ontology.getDataPropertiesInSignature().size());
            System.out.println("\nIndividuals: " + root_ontology.getIndividualsInSignature().size());


        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
            System.exit(0);
        }

    }

    static void reloadOntology(){
        manager.removeOntology(root_ontology);
        manager = OWLManager.createOWLOntologyManager();
        try {
            root_ontology = manager.loadOntology(IRI.create(iri_onto));
        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
        }
    }


    static void unloadOntology(){
        manager.removeOntology(root_ontology);
        System.out.println("Unloaded");
    }

}






