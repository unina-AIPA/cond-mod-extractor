package it.unina.dieti;

//import com.sun.istack.internal.NotNull;
import org.jetbrains.annotations.NotNull;

import org.junit.AfterClass;
import org.junit.Before;
import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.io.OWLFunctionalSyntaxOntologyFormat;
import sun.misc.GC;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
//import org.semanticweb.owlapi.model.parameters.Imports;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.*;

import java.util.HashSet;
import java.util.Set;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;

import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.ox.cs.JRDFox.JRDFStoreException;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;

///////////////////////////////////////

import java.util.Collection;

import java.util.Iterator;

import org.semanticweb.HermiT.Configuration;
import org.semanticweb.HermiT.model.Atom;
import org.semanticweb.HermiT.model.DLClause;
import org.semanticweb.HermiT.model.DLOntology;
import org.semanticweb.HermiT.structural.OWLClausification;
import org.semanticweb.owlapi.model.OWLAxiom;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLDataPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLDataPropertyRangeAxiom;
import org.semanticweb.owlapi.model.OWLDifferentIndividualsAxiom;
import org.semanticweb.owlapi.model.OWLIndividualAxiom;
import org.semanticweb.owlapi.model.OWLNegativeDataPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLNegativeObjectPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.OWLSameIndividualAxiom;
import org.semanticweb.owlapi.model.OWLSubPropertyChainOfAxiom;
import org.semanticweb.owlapi.model.OWLTransitiveObjectPropertyAxiom;
import uk.ac.ox.cs.pagoda.approx.RLPlusOntology;
import uk.ac.ox.cs.pagoda.constraints.NullaryBottom;
import uk.ac.ox.cs.pagoda.owl.OWLHelper;
import uk.ac.ox.cs.prism.RedundantAxiomRepairer;

import javax.annotation.Nonnull;


public class CModTest {


//    static long BOT_OWLAPI_S, STAR_OWLAPI_S, COND_BOT_OWLAPI_S, COND_STAR_OWLAPI_S;

//    static long BOT_OWLAPI_T, STAR_OWLAPI_T, COND_BOT_OWLAPI_T, COND_STAR_OWLAPI_T;


    static ArrayList<Integer> signatureSize=new ArrayList<Integer>();

    static ArrayList<Integer> numberOfClassesInSignature=new ArrayList<Integer>();
    static ArrayList<Integer> numberOfPropertiesInSignature=new ArrayList<Integer>();
    static ArrayList<Integer> numberOfNamedIndividualsInSignature=new ArrayList<Integer>();
    static ArrayList<Long> botOWLApiSize=new ArrayList<Long>();
    static ArrayList<Long> starOWLApiSize=new ArrayList<Long>();
    static ArrayList<Long> condBotOWLApiSize=new ArrayList<Long>();
    static ArrayList<Long> condStarOWLApiSize=new ArrayList<Long>();

    static ArrayList<Long> prismSize=new ArrayList<Long>();

    static ArrayList<Long> combinedSize=new ArrayList<Long>();

    static ArrayList<Long> botOWLApiTmp=new ArrayList<Long>();
    static ArrayList<Long> starOWLApiTmp=new ArrayList<Long>();
    static ArrayList<Long> condBotOWLApiTmp=new ArrayList<Long>();
    static ArrayList<Long> condStarOWLApiTmp=new ArrayList<Long>();

    static ArrayList<Long> prismTmp=new ArrayList<Long>();

    static ArrayList<Long> combinedTmp=new ArrayList<Long>();
    private static final boolean INCLUDED=true;
    static OWLOntology root_ontology;
    static String root_ontology_iri;
    static OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
    static String iri_onto;
    static Set<OWLAxiom> axioms;

    static OWLOntology normalisedOntology;
    static Set<OWLAxiom> normalisedAxioms;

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



    static enum TestCase {BIOPORTAL, DOLCE, DOLCE_NO_ABOX}

    static enum PrismOption{WITH_PRISM,WITHOUT_PRISM}

    static enum SignatureType {GENUINE, RANDOM}

    static TestCase ontype;

    static int ontology_index;

    static SignatureType sigtype;

    static PrismOption prismOption;

    static String[] ontologies;



    public static void oldMain(String[] args) throws FileNotFoundException, NumberFormatException, OWLOntologyCreationException, OWLOntologyStorageException  {

        if (args.length != 4) System.exit(0);

        ontype = (args[0].equals("BIOPORTAL")) ? TestCase.BIOPORTAL : TestCase.DOLCE;

        if (args[0].equals("BIOPORTAL")) {
            ontype = TestCase.BIOPORTAL;
        } else if (args[0].equals("DOLCE")) {
            ontype = TestCase.DOLCE;
        } else {
            ontype = TestCase.DOLCE_NO_ABOX;
        }

        sigtype= (args[1].equals("GENUINE"))? SignatureType.GENUINE : SignatureType.RANDOM;

        prismOption=(ontype==TestCase.BIOPORTAL || Generals.withoutPrism())? PrismOption.WITHOUT_PRISM:PrismOption.WITH_PRISM;

        folder = args[2];

        System.out.println("Test folder: "+folder);

        ontology_index = Integer.parseInt(args[3]);

        ontologies = selectOntologies(folder, ontype, ontology_index);

        //Set the output File
        String outputFileName;
        if(ontype == TestCase.BIOPORTAL) {
            outputFileName = args[0] + "_" + args[1] + "_" + "SignatureOutput.txt";
        } else {
            String prismValue;
            if(prismOption == PrismOption.WITH_PRISM) {
                prismValue = "WITH_PRISM";
            } else {
                prismValue = "WITHOUT_PRISM";
            }
            outputFileName = args[0] + "_" + args[1] + "_" + prismValue + "_" + "SignatureOutput.txt";
        }

        System.out.println("Output file: "+outputFileName);

        PrintStream console = System.out;

        File file = new File(outputFileName);
        FileOutputStream fos;
        try {
            fos = new FileOutputStream(file, true);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
        PrintStream ps = new PrintStream(fos);
        System.setOut(ps);

        //Execute tests over ontologies

        for(int i = 0; i < ontologies.length; i++) {
            System.out.println("\n\n\nOntology: " + ontologies[i] + "\n\n\n" );
            if(Generals.debug()) System.err.println("\n\n\nOntology: " + ontologies[i] + "\n\n\n" );
            iri_onto = ontologies[i];
            loadOntology();

            try {
                new CModTest().run();
            } catch (FileNotFoundException | OWLOntologyCreationException | JRDFStoreException e) {
                e.printStackTrace();
            }

            unloadOntology();
        }

        System.setOut(console);

        System.exit(0);
    }

    public void run() throws JRDFStoreException, FileNotFoundException, OWLOntologyCreationException{

        inizializeStatContainers();

        if(Generals.debug()){
            System.err.println("# " + axioms.size() + "normalised axioms");
            int sigSize = getRelevantEntitiesInSignature(root_ontology.getSignature()).size();
            System.err.println("# " + sigSize + "predicates in normalised ontology");
        }

        Set<Set<OWLEntity>>  signatures = selectSignatures();

        //Run tests on the selected signatures

        int counter = 0;
        for (Set<OWLEntity>  signature: signatures){
            if(Generals.debug()){
                System.err.println("# run number "+ counter++);
                for (OWLEntity e: signature) {
                    if(e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                    if(e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                    if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.err.println("Class:" + e.getIRI());
                }
            }

            try {
                extractModulesForSignature(signature);
            } catch (Exception e) {
                reloadOntology();
                counter--;
                System.out.println("\nCATCHED EXCEPTION\n");
            }
        }

        printStatistics();




        unloadOntology();
    }


    public void extractModulesForSignature(Set<OWLEntity> signature) throws JRDFStoreException, FileNotFoundException, OWLOntologyCreationException{

        long tmp, size;
        int numC=0;
        int numP=0;
        int numI=0;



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
        //SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.BOT, 1);
        //size =(long) logicalAxioms(localityExtractor.extract(signature)).size();
        //tmp = (System.currentTimeMillis() - t);
        //s = s + size + " \t " + tmp + " \t ";

        //botOWLApiSize.add(size);
        //botOWLApiTmp.add(tmp);


        //reloadOntology();
        //t = System.currentTimeMillis();
        ////System.err.println("# STAR_OWLAPI");
        //localityExtractor = new SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.STAR, 1);
        //size = (long) logicalAxioms(localityExtractor.extract(signature)).size();
        //tmp = (System.currentTimeMillis() - t);
        //s = s + size + " \t " + tmp + " \t ";

        //starOWLApiSize.add(size);
        //starOWLApiTmp.add(tmp);


        //reloadOntology();
        //t = System.currentTimeMillis();
        ////System.err.println("# COND_BOT_OWLAPI");
        //it.unina.dieti.SyntacticLocalityModuleExtractor condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.BOT);
        //size = (long) logicalAxioms(condLocalityExtractor.extract(signature)).size();
        //tmp = (System.currentTimeMillis() - t);
        //s = s + size + " \t " + tmp + " \t ";

        //condBotOWLApiSize.add(size);
        //condBotOWLApiTmp.add(tmp);


        //reloadOntology();
        t = System.currentTimeMillis();
        //System.err.println("# COND_STAR_OWLAPI");
        it.unina.dieti.SyntacticLocalityModuleExtractor condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.STAR);
        size = (long) logicalAxioms(condLocalityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";

        condStarOWLApiSize.add(size);
        condStarOWLApiTmp.add(tmp);

        if(prismOption==PrismOption.WITH_PRISM){
            PrisM prisMextractor;
            reloadOntology();
            t = System.currentTimeMillis();
            //System.out.println("# MODEL_INSEPARABILITY");
            prisMextractor = new PrisM(normalisedOntology, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);
            size = prisMextractor.extract(signature).size();
            prisMextractor.finishDisposal();
            tmp = (System.currentTimeMillis() - t);
            s = s + size + " \t " + tmp + " \t ";

            prismSize.add(size);
            prismTmp.add(tmp);

            PrisM prisMextractor1;
            reloadOntology();
            t = System.currentTimeMillis();
            //System.out.println("# MODEL_INSEPARABILITY");

            //first version
            //condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, normalisedOntology, ModuleType.STAR);
            //OWLOntology o1=manager.createOntology(condLocalityExtractor.extract(signature));
            //prisMextractor1 = new PrisM(o1, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);

            //second version
            condLocalityExtractor = new it.unina.dieti.SyntacticLocalityModuleExtractor(manager, root_ontology, ModuleType.STAR);
            Set<OWLAxiom> normalizedExtrAxioms=getNormalisedAxioms(manager.createOntology(condLocalityExtractor.extract(signature)));
            OWLOntology o1=manager.createOntology(normalizedExtrAxioms);
            prisMextractor1 = new PrisM(o1, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);

            size = prisMextractor1.extract(signature).size();
            prisMextractor1.finishDisposal();
            tmp = (System.currentTimeMillis() - t);
            s = s + size + " \t " + tmp + " \t ";

            combinedSize.add(size);
            combinedTmp.add(tmp);



        }


        System.err.println(s);



    }

    Set<Set<OWLEntity>> selectSignatures(){
        Set<Set<OWLEntity>> singatures;
        return (sigtype==SignatureType.GENUINE)? selectGenuineSignatures() : selectRandomSignatures();
    }


    Set<Set<OWLEntity>> selectGenuineSignatures(){
        Set<Set<OWLEntity>> signatures=new HashSet<>();

        Set<OWLAxiom> axioms = selectAxioms();

        for (OWLAxiom ax : axioms) {
            Set<OWLEntity> signature = getRelevantEntitiesInSignature(
                    ax.getSignature());
            if(Generals.debug()){
                System.err.println("Selected signature: ");
                for (OWLEntity e : signature) {
                    if (e instanceof OWLNamedIndividual) System.err.println("Individual:" + e.getIRI());
                    if (e instanceof OWLObjectProperty) System.err.println("Property:" + e.getIRI());
                    if (e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing()))
                        System.err.println("Class:" + e.getIRI());
                }
            }
            signatures.add(signature);
        }

        return signatures;
    }

    Set<OWLEntity> getRelevantEntitiesInSignature(@NotNull  Set<OWLEntity> sig) {
        if (prismOption == PrismOption.WITH_PRISM)
            return getClassesAndObjectsInSignature(sig);
        else
            return getClassesInstancesAndObjectsInSignature(sig);
    }
    protected Set<OWLAxiom> selectAxioms(){
        Set<OWLAxiom> axioms = new HashSet<OWLAxiom>();
        for (OWLAxiom ax : CModTest.axioms)
            if (getRelevantEntitiesInSignature(ax.getSignature()).size() > 1)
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
                    if (getRelevantEntitiesInSignature(ax.getSignature()).size() < 2){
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

    protected OWLAxiom[] indexAxioms(Set<OWLAxiom> axioms){
        OWLAxiom[] ret = new OWLAxiom[axioms.size()];
        int counter = 0;
        for (OWLAxiom ax : axioms)
            if (getRelevantEntitiesInSignature(ax.getSignature()).size()>1)
                ret[counter++] = ax;
        return ret;
    }

    Set<Set<OWLEntity>> selectRandomSignatures(){
        Set<Set<OWLEntity>> signatures=new HashSet<>();

        while (signatures.size() < nIterations){
            int bound01=computeBound(0.001);
            int bound10=computeBound(0.1);
            Set<OWLEntity> signature = selectRandomSignature(bound01);//1000);
            if (signature.size() < 10)  signature = selectRandomSignature( bound10);
            if (signature.size() < 4) continue;
            if (alreadyEncountered(signature, signatures)) continue;
            signatures.add(signature);
        }
        return signatures;
    }

    int computeBound(double ratio){
        return  (int) Math.ceil(root_ontology.getSignature().size()*ratio);

    }

    protected Set<OWLEntity> selectRandomSignature(int bound){
        Set<OWLEntity> selected = new HashSet<OWLEntity>();
        Set<OWLEntity> rootSignature=root_ontology.getSignature();
        Random r = new Random();
        Set<OWLEntity> es = getRelevantEntitiesInSignature(rootSignature);
        double threshold=((double)bound)/es.size();
        for (OWLEntity e : es)
            if (r.nextDouble() < threshold){//0.1% of the signature
                selected.add(e);
            }

        return selected;
    }

    void inizializeStatContainers(){
        //BOT_OWLAPI_S = 0; STAR_OWLAPI_S = 0; COND_BOT_OWLAPI_S = 0; COND_STAR_OWLAPI_S = 0;
        //BOT_OWLAPI_T = 0; STAR_OWLAPI_T = 0; COND_BOT_OWLAPI_T = 0; COND_STAR_OWLAPI_T = 0;


        botOWLApiSize.clear();
        botOWLApiTmp.clear();
        starOWLApiSize.clear();
        starOWLApiTmp.clear();
        condBotOWLApiSize.clear();
        condBotOWLApiTmp.clear();
        condStarOWLApiSize.clear();
        condStarOWLApiTmp.clear();
        prismSize.clear();
        prismTmp.clear();
        combinedSize.clear();
        combinedTmp.clear();
        signatureSize.clear();
        numberOfClassesInSignature.clear();
        numberOfPropertiesInSignature.clear();
        numberOfPropertiesInSignature.clear();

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

            int ObjectPropertyAssertionsCount = 0;
            for(OWLAxiom ax : root_ontology.getABoxAxioms(INCLUDED)) {
                if (ax.isOfType(AxiomType.DATA_PROPERTY_ASSERTION) || ax.isOfType(AxiomType.OBJECT_PROPERTY_ASSERTION))
                    ObjectPropertyAssertionsCount++;
            }
            System.out.println("\nObjectProperties assertions:" + ObjectPropertyAssertionsCount);

            if(prismOption==PrismOption.WITH_PRISM){
                normalisedAxioms = getNormalisedAxioms(root_ontology);
                normalisedOntology = manager.createOntology(normalisedAxioms, IRI.create(root_ontology_iri.replace(".owl", "_normalised.owl")));
            }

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

        if(prismOption==PrismOption.WITH_PRISM){
            manager.removeOntology(normalisedOntology);
            manager = OWLManager.createOWLOntologyManager();
            try {
                normalisedOntology = manager.createOntology(normalisedAxioms, IRI.create(root_ontology_iri.replace(".owl", "_normalised_RTBox.owl")));
            } catch (OWLOntologyCreationException e) {
                e.printStackTrace();
            }
        }

    }

    static void unloadOntology(){
        manager.removeOntology(root_ontology);
        if(prismOption == PrismOption.WITH_PRISM) {
            manager.removeOntology(normalisedOntology);
        }
        manager = OWLManager.createOWLOntologyManager();
        System.out.println("Unloaded");
    }


    protected static Set<OWLAxiom> getNormalisedAxioms(OWLOntology o) throws OWLOntologyCreationException {
        RLPlusOntology owlOntology = new RLPlusOntology();
        owlOntology.load(o, new NullaryBottom());
        owlOntology.simplify();
        Set<OWLAxiom> ret = clausifyAndTurnToAxioms(owlOntology.getTBox());
        if (ontype != TestCase.DOLCE_NO_ABOX) {
            String aboxOWLFile = owlOntology.getABoxPath();
            ret.addAll(OWLHelper.loadOntology(aboxOWLFile).getAxioms());
        }
        return ret;
    }

    protected static Set<OWLAxiom> clausifyAndTurnToAxioms(OWLOntology ontology) {
        OWLClausification clausifier = new OWLClausification(new Configuration());
        OWLOntology filteredOntology = null;
        OWLOntologyManager manager = ontology.getOWLOntologyManager();

        try {
            filteredOntology = manager.createOntology();
        } catch (OWLOntologyCreationException var10) {
            var10.printStackTrace();
        }

        Set<OWLAxiom> ret = new HashSet();
        Iterator var5 = ontology.getImportsClosure().iterator();

        Iterator var7;
        while(var5.hasNext()) {
            OWLOntology onto = (OWLOntology)var5.next();
            var7 = onto.getAxioms().iterator();

            while(var7.hasNext()) {
                OWLAxiom axiom = (OWLAxiom)var7.next();
                if (axiom instanceof OWLTransitiveObjectPropertyAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLSubPropertyChainOfAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLSameIndividualAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLDifferentIndividualsAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLNegativeObjectPropertyAssertionAxiom) {
                    ret.add(axiom);
                } else if (!(axiom instanceof OWLNegativeDataPropertyAssertionAxiom) && !(axiom instanceof OWLDataPropertyAssertionAxiom) && !(axiom instanceof OWLDataPropertyRangeAxiom)) {
                    manager.addAxiom(filteredOntology, axiom);
                }
            }
        }

        DLOntology dlOntology = (DLOntology)clausifier.preprocessAndClausify(filteredOntology, (Collection)null)[1];
        clausifier = null;
        OWLDataFactory factory = ontology.getOWLOntologyManager().getOWLDataFactory();
        var7 = dlOntology.getDLClauses().iterator();

        while(var7.hasNext()) {
            DLClause clause = (DLClause)var7.next();
            ret.add(RedundantAxiomRepairer.repair(OWLHelper.getOWLAxiom(ontology, clause), factory));
        }

        Iterator var15 = dlOntology.getPositiveFacts().iterator();

        while(var15.hasNext()) {
            Atom atom = (Atom)var15.next();
            OWLIndividualAxiom axiom;
            if ((axiom = OWLHelper.getABoxAssertion(manager.getOWLDataFactory(), atom)) != null) {
                ret.add(axiom);
            }
        }

        return ret;
    }


    protected static String[] selectOntologies(String folder, TestCase ontype, int ontology_index){
        String[] args=null;
        switch (ontype){
            case BIOPORTAL:
                args= new String[]{
                        folder + "/1-insecth.insecth.3.owl.xml",
                        folder + "/2-admin.nurse-administrator.1.owl.xml",
                        folder + "/3-surgical.nurse-surgical.1.owl.xml",
                        folder + "/4-trans.nurse-transitional.1.owl.xml",
                        folder + "/5-nmosp.neuromorphoorg-species-ontology.15.owl.xml",
                        folder + "/6-nemo.neural-electromagnetic-ontology.24.owl.xml",
                        folder + "/7-mwla.medical-web-lifestyle-aggregator.1.owl.xml",
                        folder + "/8-ccon.cerrado-concepts-and-plant-community-dynamics.8.owl.xml",
                        folder + "/9-bof.biodiversity-ontology.2.owl.xml",
                        folder + "/10-nmobr.neuromorphoorg-brain-region-ontologies.30.owl.xml",
                        folder + "/11-hao.hymenoptera-anatomy-ontology.24.owl.xml",
                        folder + "/12-ontoad.bilingual-ontology-of-alzheimers-disease-and-related-diseases.2.owl.xml",
                        folder + "/13-mono.monogenean-ontology.2.owl.xml",
                        folder + "/14-pdo_cas.plant-diversity-ontology.1.owl.xml",
                        folder + "/15-cu-vo.venom-ontology.1.owl.xml",
                        folder + "/16-ncit.national-cancer-institute-thesaurus.47.owl.xml",
                        folder + "/17-biomodels.biomodels-ontology.3.owl.xml"
                        };
                break;
            case DOLCE:
            case DOLCE_NO_ABOX:
                String[] dolce_ontologies = new String[] {
                        folder + "/00001_normalised4PrisM.owl",
                        folder + "/00024_normalised4PrisM.owl",
                        folder + "/00347_normalised4PrisM.owl", // fallisce-random
                        folder + "/00350_normalised4PrisM.owl",
                        folder + "/00351_normalised4PrisM.owl",
                        folder + "/00354_normalised4PrisM.owl",
                        folder + "/00463_normalised4PrisM.owl",
                        folder + "/00471_normalised4PrisM.owl",
                        //folder + "/00477_normalised4PrisM.owl", // fallisce-genuine; fallisce-random
                        folder + "/00545_normalised4PrisM.owl",
                        folder + "/00775_normalised4PrisM.owl"
                };
                args= new String[]{
                        dolce_ontologies[ontology_index],
                        };
                break;
            default:
                System.out.println("Invalid Test Case.");
                System.exit(0);
        }
        return args;

    }

    protected static Set<OWLAxiom> logicalAxioms(Set<OWLAxiom> axioms) {
        Set<OWLAxiom> logicalAxioms = new HashSet<>();
        for (OWLAxiom axiom : axioms) {
            if (axiom.isOfType(AxiomType.TBoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.ABoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.RBoxAxiomTypes)) {
                logicalAxioms.add(axiom);
            }
        }

        return logicalAxioms;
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


    protected void printStatistics() {
        long signatureSizeLength = (long) signatureSize.size();

        long botSizeLength= (long) botOWLApiSize.size();
        long botTmpLength= (long) botOWLApiTmp.size();

        long starSizeLength= (long) botOWLApiSize.size();
        long starTmpLength= (long) botOWLApiTmp.size();

        long condBotSizeLength= (long) condBotOWLApiSize.size();
        long condBotTmpLength= (long) condBotOWLApiTmp.size();

        long condStarSizeLength= (long) condStarOWLApiSize.size();
        long condStarTmpLength= (long) condStarOWLApiTmp.size();

        long prismSizeLength= (long) prismSize.size();
        long prismTmpLength= (long) prismTmp.size();

        long combinedSizeLength= (long) combinedSize.size();
        long combinedTmpLength= (long) combinedTmp.size();



        double signatureSizeAverage, botSizeAverage, botTmpAverage, starSizeAverage, starTmpAverage,
                condBotSizeAverage, condBotTmpAverage, condStarSizeAverage, condStarTmpAverage,
                prismSizeAverage,prismTmpAverage, combinedSizeAverage, combinedTmpAverage;

        double signatureSizeSD, botSizeSD, botTmpSD, starSizeSD, starTmpSD,
                condBotSizeSD, condBotTmpSD, condStarSizeSD, condStarTmpSD,
                prismSizeSD,prismTmpSD, combinedSizeSD, combinedTmpSD;

        long signatureSizeMedian, botSizeMedian, botTmpMedian, starSizeMedian, starTmpMedian,
                condBotSizeMedian, condBotTmpMedian, condStarSizeMedian, condStarTmpMedian,
                prismSizeMedian, prismTmpMedian,  combinedSizeMedian, combinedTmpMedian;

        int totNumClasses=numberOfClassesInSignature.stream().mapToInt(Integer::intValue).sum();
        int totNumProperties=numberOfPropertiesInSignature.stream().mapToInt(Integer::intValue).sum();
        int totNumNamedIndividuals=numberOfNamedIndividualsInSignature.stream().mapToInt(Integer::intValue).sum();

        double percOfClasses= ((double) totNumClasses/(totNumClasses+totNumProperties+totNumNamedIndividuals))*100;
        double percOfProp= ((double) totNumProperties/(totNumClasses+totNumProperties+totNumNamedIndividuals))*100;
        double percOfIndiv= ((double) totNumNamedIndividuals/(totNumClasses+totNumProperties+totNumNamedIndividuals))*100;


        //Sort Data
        Collections.sort(signatureSize);
        Collections.sort(botOWLApiSize);
        Collections.sort(botOWLApiTmp);
        Collections.sort(starOWLApiSize);
        Collections.sort(starOWLApiTmp);
        Collections.sort(condBotOWLApiSize);
        Collections.sort(condBotOWLApiTmp);
        Collections.sort(condStarOWLApiSize);
        Collections.sort(condStarOWLApiTmp);
        Collections.sort(prismSize);
        Collections.sort(prismTmp);
        Collections.sort(combinedSize);
        Collections.sort(combinedTmp);


        //Compute average, SD adn median for the variable Size
        long signatureSizeAcc=0;
        for(int i = 0; i < signatureSizeLength; i++)
            signatureSizeAcc+=signatureSize.get(i);
        signatureSizeAverage = ((double) signatureSizeAcc) / signatureSizeLength;

        double quadSignatureSizeAcc=0;
        for(int i=0;i<signatureSizeLength ;i++)
            quadSignatureSizeAcc+= Math.pow(signatureSize.get(i)-signatureSizeAverage,2);
        signatureSizeSD=  Math.sqrt(quadSignatureSizeAcc/(signatureSizeLength-1));

        signatureSizeMedian=signatureSize.get((int)signatureSizeLength/2);

        /*long botSizeAcc=0;
        for(int i=0;i<botSizeLength ;i++)
            botSizeAcc+=botOWLApiSize.get(i);
        botSizeAverage=((double) botSizeAcc)/botSizeLength;

        double quadBotSizeAcc=0;
        for(int i=0;i<botSizeLength ;i++)
            quadBotSizeAcc+= Math.pow(botOWLApiSize.get(i)-botSizeAverage,2);
        botSizeSD=  Math.sqrt(quadBotSizeAcc/(botSizeLength-1));

        botSizeMedian=botOWLApiSize.get((int)botSizeLength/2);*/

        /*long starSizeAcc=0;
        for(int i=0;i<starSizeLength ;i++)
            starSizeAcc+=starOWLApiSize.get(i);
        starSizeAverage=((double) starSizeAcc)/starSizeLength;

        double quadStarSizeAcc=0;
        for(int i=0;i<starSizeLength ;i++)
            quadStarSizeAcc+= Math.pow(starOWLApiSize.get(i)-starSizeAverage,2);
        starSizeSD= Math.sqrt(quadStarSizeAcc/(starSizeLength-1));

        starSizeMedian=starOWLApiSize.get((int)starSizeLength/2);*/

        /*long condBotSizeAcc=0;
        for(int i=0;i<condBotSizeLength ;i++)
            condBotSizeAcc+=condBotOWLApiSize.get(i);
        condBotSizeAverage=((double) condBotSizeAcc)/condBotSizeLength;

        double quadCondBotSizeAcc=0;
        for(int i=0;i<condBotSizeLength ;i++)
            quadCondBotSizeAcc+= Math.pow(condBotOWLApiSize.get(i)-condBotSizeAverage,2);
        condBotSizeSD=  Math.sqrt(quadCondBotSizeAcc/(condBotSizeLength-1));

        condBotSizeMedian=condBotOWLApiSize.get((int)condBotSizeLength/2);*/

        long condStarSizeAcc=0;
        for(int i=0;i<condStarSizeLength ;i++)
            condStarSizeAcc+=condStarOWLApiSize.get(i);
        condStarSizeAverage=((double) condStarSizeAcc)/condStarSizeLength;

        double quadCondStarSizeAcc=0;
        for(int i=0;i<condStarSizeLength ;i++)
            quadCondStarSizeAcc+= Math.pow(condStarOWLApiSize.get(i)-condStarSizeAverage,2);
        condStarSizeSD=  Math.sqrt(quadCondStarSizeAcc/(condStarSizeLength-1));

        condStarSizeMedian=condStarOWLApiSize.get((int)condStarSizeLength/2);

        prismSizeAverage = 0;
        prismSizeSD = 0;
        prismSizeMedian = 0;
        if(prismSizeLength > 0) {
            long prismSizeAcc = 0;
            for (int i = 0; i < prismSizeLength; i++)
                prismSizeAcc += prismSize.get(i);
            prismSizeAverage = ((double) prismSizeAcc) / prismSizeLength;

            double quadPrismSizeAcc = 0;
            for (int i = 0; i < prismSizeLength; i++)
                quadPrismSizeAcc += Math.pow(prismSize.get(i) - prismSizeAverage, 2);
            prismSizeSD = Math.sqrt(quadPrismSizeAcc / (prismSizeLength - 1));

            prismSizeMedian = prismSize.get((int) prismSizeLength / 2);
        }

        combinedSizeAverage = 0;
        combinedSizeSD = 0;
        combinedSizeMedian = 0;

        if(combinedSizeLength > 0) {
            long combinedSizeAcc = 0;
            for (int i = 0; i < combinedSizeLength; i++)
                combinedSizeAcc += combinedSize.get(i);
            combinedSizeAverage = ((double) combinedSizeAcc) / combinedSizeLength;

            double quadCombinedSizeAcc = 0;
            for (int i = 0; i < combinedSizeLength; i++)
                quadCombinedSizeAcc += Math.pow(combinedSize.get(i) - combinedSizeAverage, 2);
            combinedSizeSD = Math.sqrt(quadCombinedSizeAcc / (combinedSizeLength - 1));

            combinedSizeMedian = combinedSize.get((int) combinedSizeLength / 2);
        }


        //Compute average and SD for the variable Tmp


        /*long botTmpAcc=0;
        for(int i=0;i<botTmpLength ;i++)
            botTmpAcc+=botOWLApiTmp.get(i);
        botTmpAverage=((double) botTmpAcc)/botTmpLength;

        double quadBotTmpAcc=0;
        for(int i=0;i<botTmpLength ;i++)
            quadBotTmpAcc+= Math.pow(botOWLApiTmp.get(i)-botTmpAverage,2);
        botTmpSD=  Math.sqrt(quadBotTmpAcc/(botTmpLength-1));


        botTmpMedian=botOWLApiTmp.get((int)botTmpLength/2);*/

        /*long starTmpAcc=0;
        for(int i=0;i<starTmpLength ;i++)
            starTmpAcc+=starOWLApiTmp.get(i);
        starTmpAverage=((double) starTmpAcc)/starTmpLength;

        double quadStarTmpAcc=0;
        for(int i=0;i<starTmpLength ;i++)
            quadStarTmpAcc+= Math.pow(starOWLApiTmp.get(i)-starTmpAverage,2);
        starTmpSD=  Math.sqrt(quadStarTmpAcc/(starTmpLength-1));

        starTmpMedian=starOWLApiTmp.get((int)starTmpLength/2);*/

        /*long condBotTmpAcc=0;
        for(int i=0;i<condBotTmpLength ;i++)
            condBotTmpAcc+=condBotOWLApiTmp.get(i);
        condBotTmpAverage=((double) condBotTmpAcc)/condBotTmpLength;

        double quadCondBotTmpAcc=0;
        for(int i=0;i<condBotTmpLength ;i++)
            quadCondBotTmpAcc+= Math.pow(condBotOWLApiTmp.get(i)-condBotTmpAverage,2);
        condBotTmpSD=  Math.sqrt(quadCondBotTmpAcc/(condBotTmpLength-1));

        condBotTmpMedian=condBotOWLApiTmp.get((int)condBotTmpLength/2);*/


        long condStarTmpAcc=0;
        for(int i=0;i<condStarTmpLength ;i++)
            condStarTmpAcc+=condStarOWLApiTmp.get(i);
        condStarTmpAverage=((double) condStarTmpAcc)/condStarTmpLength;

        double quadCondStarTmpAcc=0;
        for(int i=0;i<condStarTmpLength ;i++)
            quadCondStarTmpAcc+= Math.pow(condStarOWLApiTmp.get(i)-condStarTmpAverage,2);
        condStarTmpSD=  Math.sqrt(quadCondStarTmpAcc/(condStarTmpLength-1));


        condStarTmpMedian=condStarOWLApiTmp.get((int)condStarTmpLength/2);


        prismTmpAverage = 0;
        prismTmpSD = 0;
        prismTmpMedian = 0;

        if(prismTmpLength > 0) {
            long prismTmpAcc = 0;
            for (int i = 0; i < prismTmpLength; i++)
                prismTmpAcc += prismTmp.get(i);
            prismTmpAverage = ((double) prismTmpAcc) / prismTmpLength;

            double quadPrismTmpAcc = 0;
            for (int i = 0; i < prismTmpLength; i++)
                quadPrismTmpAcc += Math.pow(prismTmp.get(i) - prismTmpAverage, 2);
            prismTmpSD = Math.sqrt(quadPrismTmpAcc / (prismTmpLength - 1));


            prismTmpMedian = prismTmp.get((int) prismTmpLength / 2);
        }

        combinedTmpAverage = 0;
        combinedTmpSD = 0;
        combinedTmpMedian = 0;

        if(combinedTmpLength > 0) {
            long combinedTmpAcc = 0;
            for (int i = 0; i < combinedTmpLength; i++)
                combinedTmpAcc += combinedTmp.get(i);
            combinedTmpAverage = ((double) combinedTmpAcc) / combinedTmpLength;

            double quadCombinedTmpAcc = 0;
            for (int i = 0; i < combinedTmpLength; i++)
                quadCombinedTmpAcc += Math.pow(combinedTmp.get(i) - combinedTmpAverage, 2);
            combinedTmpSD = Math.sqrt(quadCombinedTmpAcc / (combinedTmpLength - 1));

            combinedTmpMedian = combinedTmp.get((int) combinedTmpLength / 2);
        }

        //print statistics

        System.out.println("\n"+"STATISTICS of "+root_ontology_iri+"\n");

        System.out.println("Signature size: "+signatureSizeAverage+"+/-"+signatureSizeSD+" "+signatureSizeMedian);

        System.out.println("Lengths: "+botSizeLength+" "+botTmpLength+" "
                +starSizeLength+" "+starTmpLength+" "+condBotSizeLength+" "
                +condStarSizeLength+" "+condStarTmpLength);

        System.out.println("Percentage of Classes/Properties/Named Individuals: "+percOfClasses+" "+percOfProp+" "+percOfIndiv);

        System.out.println("Type: mean +/- SD median");

        //System.out.println("BOT SIZE: "+botSizeAverage+"+/-"+botSizeSD+" "+botSizeMedian);
        //System.out.println("STAR SIZE: "+starSizeAverage+"+/-"+starSizeSD+" "+starSizeMedian);
        //System.out.println("CBOT SIZE: "+condBotSizeAverage+"+/-"+condBotSizeSD+" "+condBotSizeMedian);
        System.out.println("CSTAR SIZE: "+condStarSizeAverage+"+/-"+condStarSizeSD+" "+condStarSizeMedian);
        if(prismOption==PrismOption.WITH_PRISM) {
            System.out.println("PRISM SIZE: " + prismSizeAverage + "+/-" + prismSizeSD + " " + prismSizeMedian);
            System.out.println("CSTAR + PRISM SIZE: " + combinedSizeAverage + "+/-" + combinedSizeSD + " " + combinedSizeMedian);
        }
        System.out.println("\n");
        //System.out.println("BOT TMP: "+botTmpAverage+"+/-"+botTmpSD+" "+botTmpMedian);
        //System.out.println("STAR TMP: "+starTmpAverage+"+/-"+starTmpSD+" "+starTmpMedian);
        //System.out.println("CBOT TMP: "+condBotTmpAverage+"+/-"+condBotTmpSD+" "+condBotTmpMedian);
        System.out.println("CSTAR TMP: "+condStarTmpAverage+"+/-"+condStarTmpSD+" "+condStarTmpMedian);
        if(prismOption==PrismOption.WITH_PRISM) {
            System.out.println("PRISM TMP: " + prismTmpAverage + "+/-" + prismTmpSD + " " + prismTmpMedian);
            System.out.println("CSTAR + PRISM TMP: " + combinedTmpAverage + "+/-" + combinedTmpSD + " " + combinedTmpMedian);

        }
        System.out.println("LATEX: " + condStarSizeAverage + "/" + condStarSizeSD + "/" + condStarSizeMedian + " & "
                                     + prismSizeAverage + "/" + prismSizeSD + "/" + prismSizeMedian + " & "
                                     + combinedSizeAverage + "/" + combinedSizeSD + "/" + combinedSizeMedian + " \\ "
                                     + condStarTmpAverage + "/" + condStarTmpSD + "/" + condStarTmpMedian + " & "
                                     + prismTmpAverage + "/" + prismTmpSD + "/" + prismTmpMedian + " & "
                                     + combinedTmpAverage + "/" + combinedTmpSD + "/" + combinedTmpMedian + " \\ ");

        System.out.println("\n");
    }


}
