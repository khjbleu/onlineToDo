package com.onlinetodo.notification;

import com.onlinetodo.core.common.datastore.UserPreferencesDataStore;
import com.onlinetodo.core.network.api.AuthApi;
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
public final class TodoFirebaseMessagingService_MembersInjector implements MembersInjector<TodoFirebaseMessagingService> {
  private final Provider<SyncManager> syncManagerProvider;

  private final Provider<UserPreferencesDataStore> userPreferencesDataStoreProvider;

  private final Provider<AuthApi> authApiProvider;

  public TodoFirebaseMessagingService_MembersInjector(Provider<SyncManager> syncManagerProvider,
      Provider<UserPreferencesDataStore> userPreferencesDataStoreProvider,
      Provider<AuthApi> authApiProvider) {
    this.syncManagerProvider = syncManagerProvider;
    this.userPreferencesDataStoreProvider = userPreferencesDataStoreProvider;
    this.authApiProvider = authApiProvider;
  }

  public static MembersInjector<TodoFirebaseMessagingService> create(
      Provider<SyncManager> syncManagerProvider,
      Provider<UserPreferencesDataStore> userPreferencesDataStoreProvider,
      Provider<AuthApi> authApiProvider) {
    return new TodoFirebaseMessagingService_MembersInjector(syncManagerProvider, userPreferencesDataStoreProvider, authApiProvider);
  }

  public static MembersInjector<TodoFirebaseMessagingService> create(
      javax.inject.Provider<SyncManager> syncManagerProvider,
      javax.inject.Provider<UserPreferencesDataStore> userPreferencesDataStoreProvider,
      javax.inject.Provider<AuthApi> authApiProvider) {
    return new TodoFirebaseMessagingService_MembersInjector(Providers.asDaggerProvider(syncManagerProvider), Providers.asDaggerProvider(userPreferencesDataStoreProvider), Providers.asDaggerProvider(authApiProvider));
  }

  @Override
  public void injectMembers(TodoFirebaseMessagingService instance) {
    injectSyncManager(instance, syncManagerProvider.get());
    injectUserPreferencesDataStore(instance, userPreferencesDataStoreProvider.get());
    injectAuthApi(instance, authApiProvider.get());
  }

  @InjectedFieldSignature("com.onlinetodo.notification.TodoFirebaseMessagingService.syncManager")
  public static void injectSyncManager(TodoFirebaseMessagingService instance,
      SyncManager syncManager) {
    instance.syncManager = syncManager;
  }

  @InjectedFieldSignature("com.onlinetodo.notification.TodoFirebaseMessagingService.userPreferencesDataStore")
  public static void injectUserPreferencesDataStore(TodoFirebaseMessagingService instance,
      UserPreferencesDataStore userPreferencesDataStore) {
    instance.userPreferencesDataStore = userPreferencesDataStore;
  }

  @InjectedFieldSignature("com.onlinetodo.notification.TodoFirebaseMessagingService.authApi")
  public static void injectAuthApi(TodoFirebaseMessagingService instance, AuthApi authApi) {
    instance.authApi = authApi;
  }
}
