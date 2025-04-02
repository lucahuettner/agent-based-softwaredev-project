package es.upm.emse.absd.ontology.secret;

import jade.content.onto.BasicOntology;
import jade.content.onto.Ontology;
import jade.content.schema.*;

public class SecretServOntology extends Ontology {

    public static final String ONTOLOGY_NAME = "SecretServ";
    // The singleton instance of this ontology
    private static final Ontology theInstance = new SecretServOntology();
    public static Ontology getInstance() { return theInstance; }


    // VOCABULARY
    public static final String SEND_SECRET="secret";
    public static final String PASSWORD="Password";
    public static final String SECRET_REQUEST="SecretRequest";
    public static final String SECRET_WORD="word";
    public static final String SECRET="Secret";

    /**
     * Constructor
     */
    private SecretServOntology(){
        super(ONTOLOGY_NAME, BasicOntology.getInstance());
        try {

            // adding AgentAction(s)
            AgentActionSchema secretRequestSchema = new AgentActionSchema(SECRET_REQUEST);
            add(secretRequestSchema, SecretRequest.class);

            // adding Predicate(s)
            PredicateSchema passwordSchema = new PredicateSchema(PASSWORD);
            add(passwordSchema, Password.class);

            // adding Concept(s)
            ConceptSchema secretSchema = new ConceptSchema(SECRET);
            add(secretSchema, Secret.class);

            // adding fields
            secretSchema.add(SECRET_WORD, (TermSchema)getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);
            passwordSchema.add(SEND_SECRET, secretSchema, ObjectSchema.MANDATORY);

        }catch (java.lang.Exception e) {
            System.err.println(e.getMessage());
        }
    }

}
