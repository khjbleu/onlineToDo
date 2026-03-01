package com.onlinetodo.notification;

import dagger.hilt.InstallIn;
import dagger.hilt.android.components.ServiceComponent;
import dagger.hilt.codegen.OriginatingElement;
import dagger.hilt.internal.GeneratedEntryPoint;
import javax.annotation.processing.Generated;

@OriginatingElement(
    topLevelClass = TodoFirebaseMessagingService.class
)
@GeneratedEntryPoint
@InstallIn(ServiceComponent.class)
@Generated("dagger.hilt.android.processor.internal.androidentrypoint.InjectorEntryPointGenerator")
public interface TodoFirebaseMessagingService_GeneratedInjector {
  void injectTodoFirebaseMessagingService(
      TodoFirebaseMessagingService todoFirebaseMessagingService);
}
