package es.upm.emse.absd.team3.agents.tribe.behaviours;

import static es.upm.emse.absd.Utils.*;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.CollectResource;
import jade.content.onto.basic.Action;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.core.AID;
import lombok.extern.java.Log;

@Log
public class CollectResourceBehaviour extends OneShotBehaviour {
    private final Codec   codec = new SLCodec();
    private final Ontology onto = OntologyWOA.getInstance();

    @Override
    public void onStart() {
        // Enable (de)serialization of CollectResource in WOA_Ontology

        myAgent.getContentManager().registerLanguage(codec);
        myAgent.getContentManager().registerOntology(onto);
        AID[] mapManagers;
        do {
            mapManagers = searchDF(myAgent, MAP_MANAGER);
        } while (mapManagers == null || mapManagers.length < 1);
    }

    @Override
    public void action() {
        // 1) Find Unit Manager
        AID[] ums = searchDF(myAgent, UNIT_MANAGER);
        if (ums == null || ums.length == 0) {
            log.warning(ANSI_RED + myAgent.getLocalName() + ": no Unit Manager found!" + ANSI_RESET);
            return;
        }
        AID um = ums[0];

        // 2) Create empty CollectResource request
        CollectResource cr = new CollectResource();
        Action wrapper = new Action(um, cr);

        ACLMessage req = new ACLMessage(ACLMessage.REQUEST);
        req.addReceiver(um);
        req.setLanguage(codec.getName());
        req.setOntology(onto.getName());

        try {
            myAgent.getContentManager().fillContent(req, wrapper);
            myAgent.send(req);
            log.info(ANSI_CYAN + myAgent.getLocalName() + ": requested resource at my current position"
                    + ANSI_RESET);
        } catch (Exception e) {
            log.severe(ANSI_RED + "Failed to send CollectResource: " + e.getMessage() + ANSI_RESET);
            e.printStackTrace();
        }
    }
}
