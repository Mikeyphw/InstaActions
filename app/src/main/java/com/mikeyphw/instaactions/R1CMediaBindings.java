package com.mikeyphw.instaactions;

import android.view.View;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Exact-build field-only bindings, resolved after APK attestation. */
final class R1CMediaBindings {
    private R1CMediaBindings() { }

    private static Class<?> type(ClassLoader loader, String name) throws ClassNotFoundException {
        return Class.forName(name, false, loader);
    }
    private static Field member(Class<?> owner, String name, Class<?> type)
            throws ReflectiveOperationException {
        Field field = R1CCleanReflection.field(owner, name);
        if (field.getType() != type || Modifier.isStatic(field.getModifiers()))
            throw new ReflectiveOperationException("field signature");
        field.setAccessible(true);
        return field;
    }

    private static boolean enumNamed(Object value, String expected) {
        return value instanceof Enum<?> && expected.equals(((Enum<?>) value).name());
    }

    static final class Reels {
        final Class<?> layoutType, holderType, componentType, modelType, mediaType, recyclerType, directModelType;
        final Field layoutHolder, holderView, holderRecycler, holderFlags, holderPosition,
                holderPreLayout, holderModel, holderComponent, componentModel, componentView,
                rootMedia, modelSource, modelKind, modelMediaType;

        Reels(ClassLoader loader) throws ReflectiveOperationException {
            layoutType = type(loader, "X.04gm");
            Class<?> holderBase = type(loader, "X.06n9");
            holderType = type(loader, "X.0Ayv");
            componentType = type(loader, "X.0B3o");
            modelType = type(loader, "X.04eU");
            mediaType = type(loader, "X.06za");
            recyclerType = type(loader, "androidx.recyclerview.widget.RecyclerView");
            if (!holderBase.isAssignableFrom(holderType) || !View.class.isAssignableFrom(recyclerType))
                throw new ReflectiveOperationException("holder shape");
            layoutHolder = member(layoutType, "A00", holderBase);
            holderView = member(holderBase, "A0I", View.class);
            holderRecycler = member(holderBase, "A0D", recyclerType);
            holderFlags = member(holderBase, "A00", int.class);
            holderPosition = member(holderBase, "A05", int.class);
            holderPreLayout = member(holderBase, "A06", int.class);
            holderModel = member(holderType, "A01", modelType);
            holderComponent = member(holderType, "A08", type(loader, "X.0RAE"));
            componentModel = member(componentType, "A00", modelType);
            componentView = member(componentType, "A0D", View.class);
            rootMedia = member(modelType, "A0g", mediaType);
            directModelType = type(loader, "X.0GJq");
            modelSource = member(modelType, "A0c", type(loader, "X.0Nfv"));
            modelKind = member(modelType, "A0e", type(loader, "X.00i3"));
            modelMediaType = member(modelType, "A0h", type(loader, "com.instagram.model.mediatype.MediaType"));
        }

        Object[] bound(View page, int position) throws ReflectiveOperationException {
            Object layout = page.getLayoutParams();
            Object recycler = page.getParent();
            if (!layoutType.isInstance(layout) || !recyclerType.isInstance(recycler)) return null;
            Object holder = layoutHolder.get(layout);
            if (!holderType.isInstance(holder) || holderView.get(holder) != page
                    || holderRecycler.get(holder) != recycler || page.getTag() != holder
                    || !R1CMediaContext.validHolder(holderFlags.getInt(holder),
                        holderPosition.getInt(holder), holderPreLayout.getInt(holder), position)) return null;
            Object model = holderModel.get(holder);
            Object component = holderComponent.get(holder);
            if (!modelType.isInstance(model) || !componentType.isInstance(component)
                    || componentModel.get(component) != model) return null;
            Object root = componentView.get(component);
            if (!(root instanceof View) || !R1CCleanViewerObserver.visibleDescendant((View) root, page)) return null;
            // A0K returns A0g for the direct native model branch. Reject ads,
            // wrapper/alternate models and carousel children instead of guessing.
            if (!directModelType.isInstance(modelSource.get(model))
                    || !enumNamed(modelKind.get(model), "ORGANIC")
                    || !enumNamed(modelMediaType.get(model), "VIDEO")) return null;
            Object media = rootMedia.get(model);
            // Root model only: do not claim a carousel child, alternate clips
            // playback model, or any other independently unverified binding.
            if (!mediaType.isInstance(media)) return null;
            return new Object[] {model, media};
        }
    }

    static final class Stories {
        final Class<?> itemType, mediaType;
        final Field root, media;
        Stories(ClassLoader loader, Class<?> fragment, Class<?> item) throws ReflectiveOperationException {
            itemType = item;
            mediaType = type(loader, "X.06za");
            root = member(fragment, "mViewRoot", type(loader,
                    "com.instagram.common.ui.widget.touchinterceptorlayout.TouchInterceptorFrameLayout"));
            if (!View.class.isAssignableFrom(root.getType()))
                throw new ReflectiveOperationException("story root shape");
            media = member(item, "A1B", mediaType);
        }
        View root(Object fragment) throws IllegalAccessException { return (View) root.get(fragment); }
        Object media(Object item) throws IllegalAccessException {
            if (!itemType.isInstance(item)) return null;
            Object value = media.get(item);
            return mediaType.isInstance(value) ? value : null;
        }
    }
}
