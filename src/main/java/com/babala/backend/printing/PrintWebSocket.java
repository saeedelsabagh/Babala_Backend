package com.babala.backend.printing;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.*;
import org.springframework.web.socket.config.annotation.*;
import java.util.concurrent.*;
import java.util.Map;
import java.time.Instant;
@Configuration @EnableWebSocket @EnableScheduling @RequiredArgsConstructor
public class PrintWebSocket implements WebSocketConfigurer {
 private final PrintCredentials credentials;
 @Value("${app.cors.allowed-origins}") private String origins;
 private final Map<String,WebSocketSession> sessions=new ConcurrentHashMap<>();
 private final java.util.concurrent.ExecutorService sender=new ThreadPoolExecutor(2,2,0L,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1000),new ThreadPoolExecutor.DiscardPolicy());
 private PrintContracts.Device device(WebSocketSession s){return (PrintContracts.Device)((org.springframework.security.core.Authentication)s.getPrincipal()).getPrincipal();}
 @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry){registry.addHandler(new BinaryWebSocketHandler(){
  @Override public void afterConnectionEstablished(WebSocketSession raw)throws Exception{var session=new ConcurrentWebSocketSessionDecorator(raw,3000,16384);var d=device(session);var previous=sessions.put(d.id(),session);if(previous!=null)previous.close(CloseStatus.NORMAL);session.sendMessage(new TextMessage("{\"type\":\"sync\"}"));}
  @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status){var d=device(session);sessions.computeIfPresent(d.id(),(id,current)->current.getId().equals(session.getId())?null:current);}
  @Override public void handleTransportError(WebSocketSession session,Throwable error)throws Exception{session.close(CloseStatus.SERVER_ERROR);}
 },"/api/print-agent/ws").setAllowedOrigins(origins.split(","));}
 @TransactionalEventListener public void changed(PrintContracts.Wake event){sender.execute(()->{for(var session:sessions.values())if(device(session).merchant().equals(event.merchant()))send(session);});}
 private void send(WebSocketSession session){try{if(!credentials.isCurrent(device(session))){session.close(CloseStatus.POLICY_VIOLATION);return;}session.sendMessage(new TextMessage("{\"type\":\"sync\"}"));}catch(Exception ignored){try{session.close();}catch(Exception unused){}}}
 @Scheduled(fixedDelay=30000) public void heartbeat(){for(var s:sessions.values())try{if(!device(s).expiresAt().isAfter(Instant.now()))s.close(CloseStatus.POLICY_VIOLATION);else s.sendMessage(new PingMessage());}catch(Exception ignored){try{s.close();}catch(Exception unused){}}}
 @jakarta.annotation.PreDestroy public void shutdown(){sender.shutdownNow();for(var s:sessions.values())try{s.close();}catch(Exception ignored){}}
}
