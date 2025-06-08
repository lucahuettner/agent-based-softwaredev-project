package es.upm.emse.absd.team1.tribe;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.team1.tribe.behaviours.TribeController.TribeControllerRegistrationBehaviour;
import es.upm.emse.absd.team1.tribe.behaviours.TribeController.TribeControllerSubscribeBehaviour;
import es.upm.emse.absd.team1.tribe.behaviours.TribeController.TribeControllerUpdateResources;
import es.upm.emse.absd.team1.tribe.model.ResourcesTribe;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;

@Log
public class TribeControllerAgent extends Agent {

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    @Getter
    @Setter
    private int phase = 0;

    @Getter
    @Setter
    private ResourcesTribe resourcesTribe;

    protected void setup() {
        // Register ontology and languaje
        getContentManager().registerLanguage(codec);
        getContentManager().registerOntology(ontology);

        resourcesTribe = new ResourcesTribe();

        Utils.register(this, TRIBE_CONTROLLER);
        log.info(ANSI_PURPLE + getLocalName() + ": has entered into the system" + ANSI_RESETGRAY);

        // Search agents yellow pages
        AID registrationManager = Utils.findAgentOrTerminate(this,REGISTRATION_MANAGER, "RegistrationManager");
        AID phaseManager = Utils.findAgentOrTerminate(this,PHASE_MANAGER, "PhaseManager");
        AID tribeAccountant = Utils.findAgentOrTerminate(this,TRIBE_ACCOUNTANT, "TribeAccountant");
        AID unitManager = Utils.findAgentOrTerminate(this,UNIT_MANAGER, "UnitManager");

        // Add the behaviour
        addBehaviour(new TribeControllerSubscribeBehaviour(this, phaseManager));
        addBehaviour(new TribeControllerRegistrationBehaviour(this, registrationManager, tribeAccountant));
        addBehaviour(new TribeControllerUpdateResources(this));
    }

    protected void takeDown() {
        Utils.deregister(this);
        log.info(getLocalName() + ": Deregistered from DF" + ANSI_RESETGRAY );
    }
}

