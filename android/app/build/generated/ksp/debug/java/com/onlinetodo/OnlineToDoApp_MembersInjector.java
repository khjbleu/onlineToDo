package com.onlinetodo;

import androidx.hilt.work.HiltWorkerFactory;
import com.onlinetodo.sync.SyncManager;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.Provider;
import dagger.internal.Providers;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;

@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class OnlineToDoApp_MembersInjector implements MembersInjector<OnlineToDoApp> {
  private final Provider<HiltWorkerFactory> workerFactoryProvider;

  private final Provider<SyncManager> syncManagerProvider;

  public OnlineToDoApp_MembersInjector(Provider<HiltWorkerFactory> workerFactoryProvider,
      Provider<SyncManager> syncManagerProvider) {
    this.workerFactoryProvider = workerFactoryProvider;
    this.syncManagerProvider = syncManagerProvider;
  }

  public static MembersInjector<OnlineToDoApp> create(
      Provider<HiltWorkerFactory> workerFactoryProvider,
      Provider<SyncManager> syncManagerProvider) {
    return new OnlineToDoApp_MembersInjector(workerFactoryProvider, syncManagerProvider);
  }

  public static MembersInjector<OnlineToDoApp> create(
      javax.inject.Provider<HiltWorkerFactory> workerFactoryProvider,
      javax.inject.Provider<SyncManager> syncManagerProvider) {
    return new OnlineToDoApp_MembersInjector(Providers.asDaggerProvider(workerFactoryProvider), Providers.asDaggerProvider(syncManagerProvider));
  }

  @Override
  public void injectMembers(OnlineToDoApp instance) {
    injectWorkerFactory(instance, workerFactoryProvider.get());
    injectSyncManager(instance, syncManagerProvider.get());
  }

  @InjectedFieldSignature("com.onlinetodo.OnlineToDoApp.workerFactory")
  public static void injectWorkerFactory(OnlineToDoApp instance, HiltWorkerFactory workerFactory) {
    instance.workerFactory = workerFactory;
  }

  @InjectedFieldSignature("com.onlinetodo.OnlineToDoApp.syncManager")
  public static void injectSyncManager(OnlineToDoApp instance, SyncManager syncManager) {
    instance.syncManager = syncManager;
  }
}
