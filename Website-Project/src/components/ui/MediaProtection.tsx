"use client";

import { useEffect } from "react";

function isMediaTarget(target: EventTarget | null): boolean {
  if (!(target instanceof Element)) return false;
  return Boolean(
    target.closest("img, picture, video, .phone-frame, [data-protected-media]")
  );
}

export function MediaProtection() {
  useEffect(() => {
    const handleContextMenu = (event: MouseEvent) => {
      if (isMediaTarget(event.target)) {
        event.preventDefault();
      }
    };

    const handleDragStart = (event: DragEvent) => {
      if (isMediaTarget(event.target)) {
        event.preventDefault();
      }
    };

    const handleCopy = (event: ClipboardEvent) => {
      if (isMediaTarget(event.target)) {
        event.preventDefault();
      }
    };

    document.addEventListener("contextmenu", handleContextMenu);
    document.addEventListener("dragstart", handleDragStart);
    document.addEventListener("copy", handleCopy);

    return () => {
      document.removeEventListener("contextmenu", handleContextMenu);
      document.removeEventListener("dragstart", handleDragStart);
      document.removeEventListener("copy", handleCopy);
    };
  }, []);

  return null;
}
