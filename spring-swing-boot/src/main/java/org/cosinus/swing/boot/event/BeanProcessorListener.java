/*
 * Copyright 2025 Cosinus Software
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *
 */

package org.cosinus.swing.boot.event;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.SimpleApplicationEventMulticaster;
import org.springframework.context.support.AbstractApplicationContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Listen the application processing beans
 * and publish corresponding {@link ApplicationContextCreationEvent}.
 * <p>
 * The events are not published through the application context multicaster,
 * because that one resolves (and creates) every {@link ApplicationListener} bean
 * on each publish. Doing so from a {@link BeanPostProcessor} leads to
 * {@link org.springframework.beans.factory.BeanCurrentlyInCreationException}
 * when a listener bean depends on the bean currently being initialized
 * (e.g. a listener defined by a non-static {@code @Bean} method of a configuration class,
 * like {@code refreshEventListener} in Spring Cloud {@code RefreshAutoConfiguration}).
 * <p>
 * Instead, the events are delivered only to the listeners already registered
 * as instances in the application context (the application startup listeners
 * and the listener beans which are already initialized), without triggering
 * the creation of any other bean.
 */
public class BeanProcessorListener implements BeanPostProcessor, ApplicationContextAware {

    private ApplicationContext applicationContext;

    private final ApplicationEventPublisher applicationEventPublisher;

    private final SimpleApplicationEventMulticaster eventMulticaster = new SimpleApplicationEventMulticaster();

    private final Set<ApplicationListener<?>> registeredListeners = new HashSet<>();

    BeanProcessorListener(ApplicationEventPublisher applicationEventPublisher) {
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Override
    public void setApplicationContext(final ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    /**
     * Used for publishing {@link ApplicationContextBeforeInitializeBeanEvent} event for every bean.
     *
     * @param bean     the current bean
     * @param beanName the bean name
     * @return the bean
     */
    @Override
    public Object postProcessBeforeInitialization(final Object bean, final String beanName) {
        publishEvent(new ApplicationContextBeforeInitializeBeanEvent(applicationContext, bean, beanName));
        return bean;
    }

    /**
     * Used for publishing {@link ApplicationContextAfterInitializeBeanEvent} event for every bean.
     *
     * @param bean     the current bean
     * @param beanName the bean name
     * @return the bean
     */
    @Override
    public Object postProcessAfterInitialization(final Object bean, final String beanName) {
        publishEvent(new ApplicationContextAfterInitializeBeanEvent(applicationContext, bean, beanName));
        return bean;
    }

    /**
     * Publish an event to the listeners already registered as instances in the application context.
     * <p>
     * Falls back to the application event publisher
     * if the application context doesn't expose its listeners.
     *
     * @param event the event to publish
     */
    private void publishEvent(final ApplicationEvent event) {
        if (applicationContext instanceof AbstractApplicationContext context) {
            synchronized (eventMulticaster) {
                syncListeners(new ArrayList<>(context.getApplicationListeners()));
            }
            eventMulticaster.multicastEvent(event);
        } else {
            applicationEventPublisher.publishEvent(event);
        }
    }

    /**
     * Keep the local multicaster listeners in sync with the application context listeners.
     *
     * @param contextListeners the current application context listeners
     */
    private void syncListeners(final List<ApplicationListener<?>> contextListeners) {
        if (registeredListeners.size() == contextListeners.size() &&
            registeredListeners.containsAll(contextListeners)) {
            return;
        }
        registeredListeners.stream()
            .filter(listener -> !contextListeners.contains(listener))
            .forEach(eventMulticaster::removeApplicationListener);
        contextListeners.stream()
            .filter(listener -> !registeredListeners.contains(listener))
            .forEach(eventMulticaster::addApplicationListener);
        registeredListeners.clear();
        registeredListeners.addAll(contextListeners);
    }
}
