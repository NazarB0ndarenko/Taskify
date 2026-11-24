import React, {
  cloneElement,
  createContext,
  useContext,
  useRef,
  useState,
} from "react";
import { createPortal } from "react-dom";
import { IoMdCloseCircle } from "react-icons/io";
import styled from "styled-components";
import { media } from "../styles/breakpoints";

const Overlay = styled.div`
  position: fixed;
  inset: 0;
  z-index: 1000;
  background-color: #00000049;
  backdrop-filter: blur(12px);
`;

const Window = styled.div`
  box-shadow: var(--shadow-lg);
  position: absolute;
  top: 50%;
  left: 50%;
  padding: 4.8rem 4.8rem 4rem;
  background-color: var(--color-grey-0);
  border: 1px solid var(--color-table-border);
  border-radius: 2rem;
  max-height: 90vh;
  max-width: 92vw;
  overflow-y: auto;

  opacity: 0;
  animation: fadeInFromBottom 400ms ease-in-out forwards;

  @keyframes fadeInFromBottom {
    from {
      opacity: 0;
      transform: translate(-50%, -40%);
    }
    to {
      opacity: 1;
      transform: translate(-50%, -50%);
    }
  }

  ${media.mobile} {
    padding: 4.8rem 2rem 2.4rem;
    border-radius: 1.6rem;
  }
`;

const CloseBtn = styled.button`
  position: absolute;
  top: 1.6rem;
  right: 1.6rem;
  border: none;
  background: none;
  color: var(--color-grey-500);
  border-radius: 50%;

  &:hover {
    color: var(--color-brand-600);
  }
`;

const ModalContext = createContext(undefined);

export const useModalContext = () => {
  const context = useContext(ModalContext);
  if (context === undefined) {
    throw new Error("useModalContext used outside the Provider");
  }
  return context;
};

/**
 * A dialog opened and closed by its parent (for content that must outlive the element that opened it,
 * e.g. a task popup while the task moves to another board column). Children can use useModalContext().
 */
export const DialogWindow = ({ onClose, children, style }) => {
  const overlay = useRef(null);

  function detectOutsideClick(e) {
    if (e.target.contains(overlay.current)) onClose();
  }

  return (
    <ModalContext.Provider
      value={{ isOpen: true, open: () => {}, close: onClose }}
    >
      {createPortal(
        <Overlay ref={overlay} onClick={detectOutsideClick}>
          <Window style={style} role="dialog">
            <CloseBtn style={style} onClick={onClose} aria-label="Close">
              <IoMdCloseCircle size={25} />
            </CloseBtn>
            {children}
          </Window>
        </Overlay>,
        document.body,
      )}
    </ModalContext.Provider>
  );
};

export const Modal = ({ triggerElement, children, style }) => {
  const [isOpen, setIsOpen] = useState(false);
  const overlay = useRef(null);

  function detectOutsideClick(e) {
    if (e.target.contains(overlay.current)) {
      setIsOpen(false);
    }
  }

  return (
    <ModalContext.Provider
      value={{
        isOpen,
        open: () => setIsOpen(true),
        close: () => setIsOpen(false),
      }}
    >
      {cloneElement(triggerElement, {
        onClick: () => setIsOpen(true),
      })}
      {isOpen &&
        createPortal(
          <Overlay ref={overlay} onClick={detectOutsideClick}>
            <Window style={style}>
              <CloseBtn style={style} onClick={() => setIsOpen(false)}>
                <IoMdCloseCircle size={25} />
              </CloseBtn>
              {children}
            </Window>
          </Overlay>,
          document.body,
        )}
    </ModalContext.Provider>
  );
};
