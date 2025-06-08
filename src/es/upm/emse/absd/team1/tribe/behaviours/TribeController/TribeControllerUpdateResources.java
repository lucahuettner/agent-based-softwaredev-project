package es.upm.emse.absd.team1.tribe.behaviours.TribeController;

import es.upm.emse.absd.Utils;
import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.InformTribeResources;
import es.upm.emse.absd.team1.tribe.TribeControllerAgent;
import jade.content.ContentElement;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import lombok.extern.java.Log;

import static es.upm.emse.absd.Utils.*;
import static es.upm.emse.absd.Utils.ANSI_RESETGRAY;

@Log
public class TribeControllerUpdateResources extends CyclicBehaviour {
    private final TribeControllerAgent tribeController;

    private final Codec codec = new SLCodec();
    private final Ontology ontology = OntologyWOA.getInstance();

    public TribeControllerUpdateResources(Agent a){
        tribeController = (TribeControllerAgent) a;
    }


    @Override
    public void action() {
        if(tribeController.getPhase()==1){
            receiveUpdatedResources();
        }
    }

    private void receiveUpdatedResources() {
        AID tribeAccountant = Utils.findAgentOrTerminate(this.getAgent(), Utils.TRIBE_ACCOUNTANT, Utils.TRIBE_ACCOUNTANT);
        ACLMessage msg = null;

        MessageTemplate messageTemplate = MessageTemplate.and(
          MessageTemplate.MatchPerformative(ACLMessage.INFORM),
          MessageTemplate.and(
                  MessageTemplate.MatchLanguage(codec.getName()),
                  MessageTemplate.and(
                          MessageTemplate.MatchOntology(ontology.getName()),
                          MessageTemplate.MatchSender(tribeAccountant)
                  )
          )
        );

        while(msg==null){
            msg = this.getAgent().receive(messageTemplate);
            if(msg!=null){
                try {
                    ContentElement ce = getAgent().getContentManager().extractContent(msg);
                    if (ce instanceof Action action) {
                        InformTribeResources informTribeResources = (InformTribeResources) action.getAction();
                        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received updated wood: " + informTribeResources.getWood().getAmountW() + ANSI_RESETGRAY);
                        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received updated gold: " + informTribeResources.getGold().getAmountG() + ANSI_RESETGRAY);
                        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received updated stone: " + informTribeResources.getStone().getAmountS() + ANSI_RESETGRAY);
                        log.info(ANSI_PURPLE + this.getAgent().getLocalName() + ": Received updated capacity: " + informTribeResources.getStorageCapacity().getSize() + ANSI_RESETGRAY);
                    } else {
                        log.severe(ANSI_RED + this.getAgent().getLocalName() + ": something went wrong with the ontology..." + ANSI_RESETGRAY);
                    }
                } catch (Codec.CodecException|OntologyException e) {
                    log.severe(ANSI_RED + this.getAgent().getLocalName() + ": Error in extracting the content of the updated resources." + ANSI_RESETGRAY);
                }
            }
        }
    }


}
