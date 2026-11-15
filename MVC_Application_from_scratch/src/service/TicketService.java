package service;

import java.util.List;
import java.util.stream.Collectors;

import dao.TicketDao;
import dto.TicketDto;

/* Описание (2026): сервис билетов: билеты рейса из TicketDao -> TicketDto (id, рейс, место). */
public class TicketService {
	// fix 2026: опечатки INSTANSE -> INSTANCE, TicketDao.getInstanse -> getInstance
	private static final TicketService INSTANCE = new TicketService();
	
	private final TicketDao ticketDao = TicketDao.getInstance();
	private TicketService() {
		
	}
	
	
	public List<TicketDto> findAllByFlightId(Long flightId) {
		return ticketDao.findAllByFlightId(flightId).stream().map(
			   ticket -> new TicketDto(ticket.getId(), 
					   ticket.getFlightId(), 
					   ticket.getSeatNum())
																 )
			   .collect(Collectors.toList());
	}
	
	public static TicketService getInstance() {
		return INSTANCE;
	}
}
