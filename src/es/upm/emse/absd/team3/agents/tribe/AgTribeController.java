package es.upm.emse.absd.team3.agents.tribe;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

import es.upm.emse.absd.team3.agents.tribe.behaviours.TribeControllerBehaviour;
import jade.content.lang.sl.SLCodec;
import jade.core.Agent;
import lombok.extern.java.Log;

@Log
public class AgTribeController extends Agent {

	protected void setup()
	{
		log.info(ANSI_CYAN + this.getLocalName() + ": I'm alive!!!");

		getContentManager().registerLanguage(new SLCodec());
		addBehaviour(new TribeControllerBehaviour());
	}
}
