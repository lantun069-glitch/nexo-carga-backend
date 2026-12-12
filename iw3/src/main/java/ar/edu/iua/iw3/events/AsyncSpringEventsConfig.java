package ar.edu.iua.iw3.events;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ApplicationEventMulticaster;
import org.springframework.context.event.SimpleApplicationEventMulticaster;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * EnableAsync vivia antes en schedules.Scheduler (job de ejemplo del
 * profesor, retirado). Lo que realmente depende de el -
 * AlarmaEmailListener.onAlarmaDisparada (TP28/TP29, F6) - necesita que
 * @Async siga activo, por eso se declara aqui en vez de desaparecer
 * junto con ese ejemplo.
 */
@Configuration
@EnableAsync
public class AsyncSpringEventsConfig {
	 @Bean(name = "applicationEventMulticaster")
	 ApplicationEventMulticaster simpleAppEventMulticaster() {
	        SimpleApplicationEventMulticaster eventMulticaster =
	          new SimpleApplicationEventMulticaster();

	        eventMulticaster.setTaskExecutor(new SimpleAsyncTaskExecutor());
	        return eventMulticaster;
	    }
}
