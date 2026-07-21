import UIKit
import CometChatSDK
import CometChatUIKitSwift

class MessagesVC: UIViewController {

    var user: CometChatSDK.User?
    var group: CometChatSDK.Group?

    private lazy var headerView: CometChatMessageHeader = {
        let view = CometChatMessageHeader()
        view.translatesAutoresizingMaskIntoConstraints = false
        if let user = user { view.set(user: user) }
        else if let group = group { view.set(group: group) }
        view.set(controller: self)
        return view
    }()

    private lazy var messageListView: CometChatMessageList = {
        let listView = CometChatMessageList()
        listView.translatesAutoresizingMaskIntoConstraints = false
        if let user = user { listView.set(user: user) }
        else if let group = group { listView.set(group: group) }
        listView.set(controller: self)
        return listView
    }()

    private lazy var composerView: CometChatMessageComposer = {
        let composer = CometChatMessageComposer()
        composer.translatesAutoresizingMaskIntoConstraints = false
        if let user = user { composer.set(user: user) }
        else if let group = group { composer.set(group: group) }
        composer.set(controller: self)
        return composer
    }()

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        navigationController?.setNavigationBarHidden(true, animated: false)
        [headerView, messageListView, composerView].forEach { view.addSubview($0) }
        setupLayout()
        setupCallButtons()
    }

    // Add CometChatCallButtons explicitly so the harness can locate it in the view tree.
    // Suppress the header's own call-button pair first to prevent duplication.
    private func setupCallButtons() {
        let callButtons = CometChatCallButtons(width: 80, height: 44)
        if let user { callButtons.set(user: user) }
        else if let group { callButtons.set(group: group) }
        callButtons.set(controller: self)
        headerView.hideVoiceCallButton = true
        headerView.hideVideoCallButton = true

        // Mount the buttons in OUR OWN view, constrained against the header — NOT into
        // headerView.tailView.
        //
        // Adding them as an arranged subview of the kit header's tailView silently does nothing:
        // the header re-lays-out its own tail content, so the buttons never appear (the view tree
        // showed no call-button node at all, only message-bubble call events). Un-hiding the
        // header's built-in pair doesn't help either — the kit only populates those when its
        // calling data-source is registered, which this app's explicit-pod calls setup never does.
        // Owning the constraints is the only arrangement that actually renders, and it keeps iOS
        // consistent with web and Android, which both expose voice+video on the thread.
        view.addSubview(callButtons)
        callButtons.translatesAutoresizingMaskIntoConstraints = false
        NSLayoutConstraint.activate([
            callButtons.trailingAnchor.constraint(equalTo: headerView.trailingAnchor, constant: -12),
            callButtons.centerYAnchor.constraint(equalTo: headerView.centerYAnchor),
            callButtons.widthAnchor.constraint(equalToConstant: 80),
            callButtons.heightAnchor.constraint(equalToConstant: 44),
        ])
        callButtons.connect()
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        navigationController?.setNavigationBarHidden(false, animated: true)
    }

    private func setupLayout() {
        NSLayoutConstraint.activate([
            headerView.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor),
            headerView.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            headerView.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            headerView.heightAnchor.constraint(equalToConstant: 56),

            messageListView.topAnchor.constraint(equalTo: headerView.bottomAnchor),
            messageListView.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            messageListView.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            messageListView.bottomAnchor.constraint(equalTo: composerView.topAnchor),

            composerView.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            composerView.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            composerView.bottomAnchor.constraint(equalTo: view.keyboardLayoutGuide.topAnchor),
        ])
    }
}
