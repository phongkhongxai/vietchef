package com.spring2025.vietchefs.unit.controllers;

import com.spring2025.vietchefs.controllers.NotificationController;
import com.spring2025.vietchefs.models.entity.Notification;
import com.spring2025.vietchefs.models.entity.NotificationRead;
import com.spring2025.vietchefs.models.entity.Role;
import com.spring2025.vietchefs.models.entity.User;
import com.spring2025.vietchefs.models.exception.GlobalExceptionHandler;
import com.spring2025.vietchefs.models.payload.requestModel.BroadcastNotificationRequest;
import com.spring2025.vietchefs.models.payload.requestModel.NotificationRequest;
import com.spring2025.vietchefs.models.payload.responseModel.NotificationCountResponse;
import com.spring2025.vietchefs.models.payload.responseModel.NotificationsResponse;
import com.spring2025.vietchefs.repositories.NotificationReadRepository;
import com.spring2025.vietchefs.repositories.NotificationRepository;
import com.spring2025.vietchefs.repositories.UserRepository;
import com.spring2025.vietchefs.services.impl.NotificationService;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.mockito.ArgumentCaptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.http.MediaType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationFlowTest {
    @AfterEach
    void resetContext() {
        SecurityContextHolder.clearContext();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.setActualTransactionActive(false);
    }

    @Test
    void routesNotificationReadsAndUpdatesThroughTheJwtOwner() throws Exception {
        var jwt = Jwt.withTokenValue("fixture").header("alg", "HS256").subject("chef-fixture").claim("userId", 42L).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        var service = mock(NotificationService.class);
        when(service.getALlNotificationsOfUser(42L, 1, 20, "createdAt", "desc")).thenReturn(new NotificationsResponse());
        when(service.countUnreadNotifications(42L)).thenReturn(new NotificationCountResponse());
        var mvc = MockMvcBuilders.standaloneSetup(new NotificationController(service)).build();

        mvc.perform(get("/api/v1/notifications/my").param("pageNo", "1").param("pageSize", "20"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/notifications/my/count")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/notifications/my").param("ids", "9", "10")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/notifications/my/all")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/notifications/my-chat")).andExpect(status().isOk());

        verify(service).getALlNotificationsOfUser(42L, 1, 20, "createdAt", "desc");
        verify(service).countUnreadNotifications(42L);
        verify(service).markAsReadByIds(42L, List.of(9L, 10L));
        verify(service).markAllAsReadByUser(42L);
        verify(service).markAllChatAsReadByUser(42L);
    }

    @Test
    void guestsCannotReadOrMarkNotifications() throws Exception {
        var service = mock(NotificationService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new NotificationController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        mvc.perform(get("/api/v1/notifications/my")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/notifications/my").param("ids", "9")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void marksSpecificIdsUsingTheRepositoryOwnerFilter() {
        var repository = mock(NotificationRepository.class);
        var users = mock(UserRepository.class);
        var reads = mock(NotificationReadRepository.class);
        var registeredAt = LocalDateTime.of(2026, 1, 1, 0, 0);
        when(users.findById(42L)).thenReturn(Optional.of(appUser(42L, "CHEF", registeredAt)));
        var service = new NotificationService(null, repository, users, null, null, null, reads);

        service.markAsReadByIds(42L, List.of(9L, 10L));
        service.markAllAsReadByUser(42L);

        verify(repository).markReadByUserAndIds(42L, List.of(9L, 10L));
        verify(repository).markPersonalInboxRead(42L);
        verify(reads).markReadByIds(42L, registeredAt, List.of(9L, 10L));
        verify(reads).markAllRead(42L, registeredAt);
    }

    @Test
    void sharedNotificationHasIndependentReadStatusAndCountsForEachUser() {
        var repository = mock(NotificationRepository.class);
        var users = mock(UserRepository.class);
        var reads = mock(NotificationReadRepository.class);
        var registeredAt = LocalDateTime.of(2026, 1, 1, 0, 0);
        when(users.findById(42L)).thenReturn(Optional.of(appUser(42L, "CUSTOMER", registeredAt)));
        when(users.findById(43L)).thenReturn(Optional.of(appUser(43L, "CHEF", registeredAt)));
        Notification announcement = new Notification();
        announcement.setId(9L);
        announcement.setNotiType("ANNOUNCEMENT");
        announcement.setTitle("VietChef");
        var page = new PageImpl<>(List.of(announcement));
        when(repository.findInboxNotifications(eq(42L), eq(true), eq(registeredAt), any(Pageable.class))).thenReturn(page);
        when(repository.findInboxNotifications(eq(43L), eq(true), eq(registeredAt), any(Pageable.class))).thenReturn(page);
        when(reads.findReadIds(42L, List.of(9L))).thenReturn(List.of(9L));
        when(reads.findReadIds(43L, List.of(9L))).thenReturn(List.of());
        when(repository.countUnreadInbox(43L, true, registeredAt)).thenReturn(1);
        var service = new NotificationService(null, repository, users, new ModelMapper(), null, null, reads);

        assertTrue(service.getALlNotificationsOfUser(42L, 0, 20, "createdAt", "desc").getContent().get(0).isRead());
        assertFalse(service.getALlNotificationsOfUser(43L, 0, 20, "createdAt", "desc").getContent().get(0).isRead());
        assertFalse(announcement.isRead());
        assertEquals(0, service.countUnreadNotifications(42L).getNotiNotChat());
        assertEquals(1, service.countUnreadNotifications(43L).getNotiNotChat());
    }

    @Test
    void hibernateResolvesTheSharedInboxQueries() {
        try (var factory = new Configuration()
                .setProperty("hibernate.dialect", "org.hibernate.dialect.MySQLDialect")
                .setProperty("hibernate.boot.allow_jdbc_metadata_access", "false")
                .addAnnotatedClass(Notification.class)
                .addAnnotatedClass(NotificationRead.class)
                .buildSessionFactory();
             var session = factory.openSession()) {
            for (var repository : List.of(NotificationRepository.class, NotificationReadRepository.class)) {
                for (var method : repository.getDeclaredMethods()) {
                    var query = method.getAnnotation(Query.class);
                    if (query != null && !query.nativeQuery()) session.createQuery(query.value());
                }
            }
        }
    }

    @Test
    void savesAndBroadcastsAfterCommitEvenWithoutADevicePushToken() {
        var repository = mock(NotificationRepository.class);
        var users = mock(UserRepository.class);
        var messaging = mock(SimpMessagingTemplate.class);
        var owner = User.builder().id(42L).username("chef-fixture").build();
        when(users.findById(42L)).thenReturn(Optional.of(owner));
        when(repository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new NotificationService(null, repository, users, null, messaging, null, null);
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();

        service.sendPushNotification(NotificationRequest.builder().userId(42L).title("Booking").body("New order").build());

        verify(repository).save(argThat(value -> value.getUserId() == 42L && value.getTitle().equals("Booking")));
        verifyNoInteractions(messaging);
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(messaging).convertAndSendToUser(eq("chef-fixture"), eq("/queue/notifications"), any(Notification.class));
    }

    @Test
    void broadcastRequiresAnAdminAndValidContent() throws Exception {
        var request = new BroadcastNotificationRequest("VietChef", "Test notice");
        var service = mock(NotificationService.class);
        when(service.sendToAppUsers(request)).thenReturn(2);

        var factory = new ProxyFactory(new NotificationController(service));
        factory.setProxyTargetClass(true);
        factory.addAdvisor(AuthorizationManagerBeforeMethodInterceptor.preAuthorize());
        var mvc = MockMvcBuilders.standaloneSetup(factory.getProxy())
                .setControllerAdvice(new GlobalExceptionHandler()).build();

        authenticate("ROLE_CUSTOMER");
        mvc.perform(post("/api/v1/notifications/send-all").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"VietChef\",\"body\":\"Test notice\"}"))
                .andExpect(status().isForbidden());

        authenticate("ROLE_ADMIN");
        mvc.perform(post("/api/v1/notifications/send-all").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"VietChef\",\"body\":\"   \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/notifications/send-all").contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"VietChef\",\"body\":\"Test notice\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.recipientCount").value(2));
        verify(service).sendToAppUsers(request);
    }

    @Test
    void broadcastStoresOneSharedNotificationAndKeepsTheRecipientCount() {
        var repository = mock(NotificationRepository.class);
        var users = mock(UserRepository.class);
        var messaging = mock(SimpMessagingTemplate.class);
        var publisher = mock(ApplicationEventPublisher.class);
        var recipients = List.of(recipient("customer-fixture"), recipient("chef-fixture"));
        when(users.findActiveAppNotificationRecipients()).thenReturn(recipients);
        when(repository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new NotificationService(null, repository, users, null, messaging, publisher, null);

        assertEquals(2, service.sendToAppUsers(new BroadcastNotificationRequest(" VietChef ", " Test notice ")));

        var saved = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(saved.capture());
        assertNull(saved.getValue().getUserId());
        assertFalse(saved.getValue().isRead());
        assertEquals("ANNOUNCEMENT", saved.getValue().getNotiType());
        assertEquals("VietChef", saved.getValue().getTitle());
        assertEquals("Test notice", saved.getValue().getMessage());
        var event = ArgumentCaptor.forClass(NotificationService.BroadcastSaved.class);
        verify(publisher).publishEvent(event.capture());
        verifyNoInteractions(messaging);
        service.deliverBroadcast(event.getValue());
        verify(messaging).convertAndSendToUser("customer-fixture", "/queue/notifications", saved.getValue());
        verify(messaging).convertAndSendToUser("chef-fixture", "/queue/notifications", saved.getValue());
    }

    private void authenticate(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("fixture", null, List.of(new SimpleGrantedAuthority(role))));
    }

    private User appUser(long id, String role, LocalDateTime registeredAt) {
        return User.builder().id(id).role(Role.builder().roleName(role).build()).createdAt(registeredAt).build();
    }

    private UserRepository.NotificationRecipient recipient(String username) {
        var recipient = mock(UserRepository.NotificationRecipient.class);
        when(recipient.getUsername()).thenReturn(username);
        return recipient;
    }
}
