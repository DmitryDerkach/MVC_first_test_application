package service;

import java.util.List;
import java.util.stream.Collectors;

import dao.FlightDao;
import dto.FlightDto;

/* Описание (2026): сервис рейсов - слой между сервлетом и DAO. Берёт сущности Flight у FlightDao и превращает их
 * в FlightDto с готовым описанием для страницы. Сервлет не знает ни про SQL, ни про колонки таблицы. */
public class FlightService {

	// fix 2026: опечатки INSTANSE -> INSTANCE, getInstanse -> getInstance (здесь и у FlightDao)
	private static final FlightService INSTANCE = new FlightService();
	private final FlightDao flightDao = FlightDao.getInstance();
	
	private FlightService() {
		
	}
	
	public List<FlightDto> findAll() {
		return flightDao.findAll().stream().map(flight -> new FlightDto(flight.getId(), String.format(" %s - %s - %s ", 
			   flight.getDepartureAirportCode(), flight.getArrivalAirportCode(), flight.getStatus()))).collect(Collectors.toList());

	}

	public static FlightService getInstance() {
		return INSTANCE;
	}
}
